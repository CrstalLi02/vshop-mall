package com.crystal.vshop.controller;

import com.crystal.vshop.dto.AuthLoginRequestDTO;
import com.crystal.vshop.dto.AuthLoginResponseDTO;
import com.crystal.vshop.dto.AuthQrCodeResponseDTO;
import com.crystal.vshop.dto.AuthRegisterRequestDTO;
import com.crystal.vshop.dto.AuthRefreshTokenRequestDTO;
import com.crystal.vshop.dto.AuthSocialAuthorizeUrlResponseDTO;
import com.crystal.vshop.dto.AuthSocialBindRequestDTO;
import com.crystal.vshop.dto.AuthUserInfoResponseDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.service.flow.IAuthLoginFlowService;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.QrLoginTicketEntity;
import com.crystal.vshop.model.auth.RegisterCommandEntity;
import com.crystal.vshop.model.auth.UserEntity;
import com.crystal.vshop.service.auth.IAuthService;
import com.crystal.vshop.common.AuthContext;
import com.crystal.vshop.common.enums.ResponseCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 认证登录入站适配器
 * <p>
 * 职责：DTO 校验与转换 → 轻量能力直调 Domain（注册/发码/刷新/登出/用户信息）、
 * 登录主流程调 flow 层（wrench 策略树）→ 包装 Response；不做任何业务逻辑。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    /** 社交授权回调 302 落地前端页（携带 platform/socialCode 由前端完成登录） */
    @Value("${auth.social.callback-frontend-url:http://localhost:8091/web/qrshop/index.html}")
    private String socialCallbackFrontendUrl;

    /**
     * state 路由白名单：前端发起授权时在 authorizeUrl 附加 state=页面标识，
     * 回调 302 优先按 state 相对路径落地对应前端页（天然适配内网穿透域名）；
     * 未携带/不在白名单时回落 auth.social.callback-frontend-url 配置。
     */
    private static final Set<String> SOCIAL_FRONTEND_PAGES = Set.of("vshop", "qrshop");

    /** 已开启的登录方式（auth.login.enabled-methods，逗号分隔 loginType；前端按此动态渲染登录 Tab） */
    @Value("${auth.login.enabled-methods:password,sms,qrcode,social_github}")
    private List<String> enabledLoginMethods;

    @Resource
    private IAuthLoginFlowService authLoginFlowService;

    @Resource
    private IAuthService authService;

    /**
     * 注册（账号密码）
     * <p>
     * 调试：{"username":"crystal","password":"123456","nickname":"Crystal"}
     */
    @PostMapping("/register")
    public Response<String> register(@RequestBody AuthRegisterRequestDTO requestDTO, HttpServletRequest request) {
        try {
            log.info("用户注册. username={}", requestDTO.getUsername());

            RegisterCommandEntity command = RegisterCommandEntity.builder()
                    .username(requestDTO.getUsername())
                    .password(requestDTO.getPassword())
                    .nickname(requestDTO.getNickname())
                    .phone(requestDTO.getPhone())
                    .ip(clientIp(request))
                    .build();
            String userId = authService.register(command);

            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(userId)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 统一登录入口（loginType 路由：password / sms / social_wechat / social_wechat_open / social_wechat_mp / qrcode）
     * <p>
     * 调试：{"loginType":"password","username":"crystal","password":"123456"}
     */
    @PostMapping("/login")
    public Response<AuthLoginResponseDTO> login(@RequestBody AuthLoginRequestDTO requestDTO, HttpServletRequest request) {
        try {
            log.info("用户登录. loginType={}", requestDTO.getLoginType());

            LoginCommandEntity command = buildLoginCommand(requestDTO, request);
            AuthTokenEntity authToken = authLoginFlowService.login(command);

            return Response.<AuthLoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toLoginResponse(authToken))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 扫码登录取二维码（匿名可访问）
     * <p>
     * PC 端先取二维码（ticket + qrUrl，前端渲染二维码图片），手机微信扫码确认后
     * （公众号事件推送 → 票据状态机流转 userId），凭 ticket 以 loginType=qrcode
     * 调统一登录接口完成登录。
     * 调试：GET /api/v1/auth/qrcode → POST /api/v1/auth/login {"loginType":"qrcode","qrTicket":"..."}
     */
    @GetMapping("/qrcode")
    public Response<AuthQrCodeResponseDTO> qrCode() {
        try {
            QrLoginTicketEntity ticketEntity = authService.createQrLoginTicket();

            return Response.<AuthQrCodeResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthQrCodeResponseDTO.builder()
                            .ticket(ticketEntity.getTicket())
                            .qrUrl(ticketEntity.getQrUrl())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 社交授权跳转地址（匿名可访问）
     * <p>
     * 开放平台扫码 / 公众号网页授权场景先取授权 URL 引导用户；
     * 授权完成回调携带授权码后，走统一登录接口完成登录。
     * 调试：GET /api/v1/auth/social-auth-url?platform=social_wechat_open&redirectUri=https://example.com/callback
     */
    @GetMapping("/social-auth-url")
    public Response<AuthSocialAuthorizeUrlResponseDTO> socialAuthUrl(@RequestParam("platform") String platform,
                                                                     @RequestParam(value = "redirectUri", required = false) String redirectUri) {
        try {
            log.info("获取社交授权地址. platform={} redirectUri={}", platform, redirectUri);
            String authorizeUrl = authService.buildSocialAuthorizeUrl(platform, redirectUri);

            return Response.<AuthSocialAuthorizeUrlResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthSocialAuthorizeUrlResponseDTO.builder()
                            .authorizeUrl(authorizeUrl)
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 查询已开启的登录方式（配置驱动：auth.login.enabled-methods）
     * <p>
     * 前端按返回动态渲染登录方式 Tab，实现「配置开了哪些、页面就展示哪些」。
     * 免登录白名单（登录前置信息）。
     * 调试：GET /api/v1/auth/methods
     */
    @GetMapping("/methods")
    public Response<List<String>> loginMethods() {
        return Response.<List<String>>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(enabledLoginMethods.stream().map(String::trim).filter(StringUtils::isNotBlank).toList())
                .build();
    }

    /**
     * 社交授权回调统一承接（GitHub 等浏览器跳转授权平台）
     * <p>
     * GitHub OAuth App 的 Authorization callback URL 配置本接口（如
     * /api/v1/auth/callback/social_github），用户授权完成后浏览器携带
     * ?code= 落地本接口，302 重定向至前端页并携带 platform/socialCode，
     * 由前端调统一登录接口（loginType=social_github）换取令牌。
     * 免登录白名单（回调本身即凭证流转，无登录态）。
     * 调试：GET /api/v1/auth/callback/social_github?code=mock:gh123
     */
    @GetMapping("/callback/{platform}")
    public void socialCallback(@PathVariable("platform") String platform,
                               @RequestParam(value = "code", required = false) String code,
                               @RequestParam(value = "state", required = false) String state,
                               HttpServletResponse response) throws IOException {
        String target;
        UriComponentsBuilder targetBuilder = StringUtils.isNotBlank(state) && SOCIAL_FRONTEND_PAGES.contains(state)
                ? UriComponentsBuilder.fromUriString("/web/" + state + "/index.html")
                : UriComponentsBuilder.fromUriString(socialCallbackFrontendUrl);
        target = targetBuilder
                .queryParam("platform", platform)
                .queryParamIfPresent("socialCode", Optional.ofNullable(StringUtils.trimToNull(code)))
                .build().toUriString();
        log.info("社交授权回调承接. platform={} state={} -> {}", platform, state, target);
        response.sendRedirect(target);
    }

    /**
     * 发送短信验证码
     * <p>
     * 调试：{"phone":"13800008000"}；Mock 渠道验证码打日志
     */
    @PostMapping("/sms/send-code")
    public Response<Boolean> sendSmsCode(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            log.info("发送短信验证码. phone={}", requestDTO.getPhone());
            authService.sendSmsCode(requestDTO.getPhone());

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 发送邮箱验证码（地址邮箱绑定/变更校验；登录态内操作）
     * <p>
     * 调试：{"email":"user@example.com"}；Mock 渠道验证码打日志
     */
    @PostMapping("/email/send-code")
    public Response<Boolean> sendEmailCode(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            log.info("发送邮箱验证码. email={}", requestDTO.getEmail());
            authService.sendEmailCode(requestDTO.getEmail());

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 刷新令牌（旋转续期）
     */
    @PostMapping("/refresh-token")
    public Response<AuthLoginResponseDTO> refreshToken(@RequestBody AuthRefreshTokenRequestDTO requestDTO) {
        try {
            log.info("刷新令牌");
            AuthTokenEntity authToken = authService.refreshToken(requestDTO.getRefreshToken());

            return Response.<AuthLoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toLoginResponse(authToken))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 登出（需鉴权）
     */
    @PostMapping("/logout")
    public Response<Boolean> logout(@RequestHeader(value = AUTH_HEADER, required = false) String authorization) {
        try {
            String accessToken = extractToken(authorization);
            log.info("用户登出");
            authService.logout(accessToken);

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 当前登录用户信息（需鉴权）
     */
    @GetMapping("/user-info")
    public Response<AuthUserInfoResponseDTO> userInfo() {
        try {
            String userId = AuthContext.getUserId();
            log.info("查询用户信息. userId={}", userId);
            UserEntity user = authService.userInfo(userId);

            return Response.<AuthUserInfoResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthUserInfoResponseDTO.builder()
                            .userId(user.getUserId())
                            .username(user.getUsername())
                            .nickname(user.getNickname())
                            .phone(user.getPhone())
                            .status(user.getStatus() == null ? null : user.getStatus().getCode())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 绑定社交账号（需鉴权，登录态 userId 为绑定主体）
     * <p>
     * 调试：POST /api/v1/auth/social/bind {"platform":"social_wechat_open","socialCode":"mock:openId123"}
     */
    @PostMapping("/social/bind")
    public Response<Boolean> socialBind(@RequestBody AuthSocialBindRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            log.info("绑定社交账号. userId={} platform={}", userId, requestDTO.getPlatform());
            authService.bindSocial(userId, requestDTO.getPlatform(), requestDTO.getSocialCode());
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(Boolean.TRUE)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    // ---------------- 内部支撑 ----------------

    private LoginCommandEntity buildLoginCommand(AuthLoginRequestDTO requestDTO, HttpServletRequest request) {
        return LoginCommandEntity.builder()
                .loginType(requestDTO.getLoginType())
                .username(requestDTO.getUsername())
                .password(requestDTO.getPassword())
                .phone(requestDTO.getPhone())
                .smsCode(requestDTO.getSmsCode())
                .socialCode(requestDTO.getSocialCode())
                .qrTicket(requestDTO.getQrTicket())
                .ip(clientIp(request))
                .build();
    }

    private AuthLoginResponseDTO toLoginResponse(AuthTokenEntity authToken) {
        return AuthLoginResponseDTO.builder()
                .accessToken(authToken.getAccessToken())
                .refreshToken(authToken.getRefreshToken())
                .expiresInMinutes(30)
                .userId(authToken.getUserId())
                .username(authToken.getUsername())
                .nickname(authToken.getNickname())
                .build();
    }

    private String extractToken(String authorization) {
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return authorization.substring(BEARER_PREFIX.length());
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        return StringUtils.isBlank(ip) ? request.getRemoteAddr() : StringUtils.split(ip, ",")[0].trim();
    }

    /**
     * AppException → 业务错误码；未知异常 → 0001 统一文案（不泄露内部细节）
     */
    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof com.crystal.vshop.common.exception.AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("认证接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
