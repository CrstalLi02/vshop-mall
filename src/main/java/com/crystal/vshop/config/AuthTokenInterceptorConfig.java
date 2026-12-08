package com.crystal.vshop.config;

import com.crystal.vshop.controller.interceptor.AdminTokenInterceptor;
import com.crystal.vshop.controller.interceptor.AuthTokenInterceptor;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 认证拦截器注册配置
 * <p>
 * 双拦截器分层：
 * ① AuthTokenInterceptor 拦截 /api/v1/** 全部业务接口（放行认证公开接口），
 *    校验商城用户令牌（JWT + Redis 登录态），userId 写入 AuthContext；
 * ② AdminTokenInterceptor 专管管理端接口，仅接受 admin_user 会话令牌——
 *    管理操作与商城用户身份完全隔离（用户令牌打管理接口一律 401）。
 * <p>
 * 资金安全：/mock-pay 为模拟支付联调入口（知道 mockPayNo 即可标记支付成功），
 * 仅 trade.pay.channel=mock 时免登录放行；真实渠道（alipay/wechat）下纳入登录拦截，
 * 防止生产环境未授权调用绕过渠道扣款。
 */
@Configuration
public class AuthTokenInterceptorConfig implements WebMvcConfigurer {

    /** 认证公开接口（匿名可访问） */
    private static final String[] AUTH_WHITELIST = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/sms/send-code",
            // 邮箱验证码（地址邮箱校验/邮箱登录前置，与短信发码对等；60s 频控防刷）
            "/api/v1/auth/email/send-code",
            "/api/v1/auth/refresh-token",
            "/api/v1/auth/social-auth-url",
            // 已开启登录方式查询（登录前置信息，前端动态渲染登录 Tab）
            "/api/v1/auth/methods",
            // 管理端登录（登录前置，账号密码）
            "/api/v1/auth/admin-login",
            // 社交授权回调统一承接（GitHub 等跳转平台回调落地，302 至前端页携带授权码）
            "/api/v1/auth/callback/**",
            // 扫码登录取二维码（手机扫码确认经公众号事件推送接口，无需登录态）
            "/api/v1/auth/qrcode",
            "/api/v1/weixin/portal/**",
            // 商品浏览（游客逛店：商城首页/详情页公开，领券/下单仍需登录）
            "/api/v1/product/page",
            "/api/v1/product/detail",
            "/api/v1/product/page-total",
            // 销售范围快照（游客可读，前端据此裁剪售卖面；下单由后端断言兜底）
            "/api/v1/product/sale-scope",
            // 收银台可见支付方式（配置驱动，逛店可见）
            "/api/v1/trade/pay-channels",
            // 交付文件下载（邮件链接免登录，随机令牌即凭证 + flow 层订单状态校验，§23）
            "/api/v1/trade/download/**",
            // 支付回调（免登录，验签/幂等保障）
            "/api/v1/payment/notify/**",
            "/api/v1/payment/refund-notify/**"
    };

    /** 管理端专用接口（仅 admin_user 会话令牌，从用户拦截器排除、由 AdminTokenInterceptor 接管） */
    private static final String[] ADMIN_ONLY_PATHS = {
            "/api/v1/product/file/**",
            "/api/v1/product/create",
            "/api/v1/product/shelf",
            "/api/v1/product/integrate",
            "/api/v1/product/refund-config",
            "/api/v1/trade/order/page-all",
            "/api/v1/trade/aftersale/list-all",
            "/api/v1/trade/coupon/page",
            "/api/v1/trade/coupon/create",
            "/api/v1/trade/coupon/update",
            "/api/v1/trade/coupon/status",
            "/api/v1/trade/aftersale/approve",
            "/api/v1/trade/aftersale/reject",
            // 管理端收货地址查询（运营查看买家地址，只读）
            "/api/v1/trade/address/admin-list",
            // 经营统计（管理侧仪表盘；挂在订单控制器路径下）
            "/api/v1/trade/order/statistics/**",
            "/api/v1/trade/order/status-counts",
            // 管理账号体系（改密/账号管理）
            "/api/v1/auth/admin-list",
            "/api/v1/auth/admin-password",
            "/api/v1/auth/admin-create",
            "/api/v1/auth/admin-status",
            "/api/v1/auth/admin-reset",
            "/api/v1/auth/admin-me",
            "/api/v1/auth/admin-logout",
            // 特例：/product/page 游客可逛，但 all=true（管理侧全量含下架）要求管理会话
            "/api/v1/product/page"
    };

    /** mock 渠道联调入口（仅 trade.pay.channel=mock 时放行） */
    private static final String MOCK_PAY_PATH = "/api/v1/trade/order/mock-pay";

    @Value("${trade.pay.channel:mock}")
    private String payChannel;

    @Resource
    private AuthTokenInterceptor authTokenInterceptor;

    @Resource
    private AdminTokenInterceptor adminTokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        List<String> exclusions = new ArrayList<>(Arrays.asList(AUTH_WHITELIST));
        if ("mock".equals(payChannel)) {
            exclusions.add(MOCK_PAY_PATH);
        }
        // 管理端接口移交 AdminTokenInterceptor，不参与用户令牌校验
        exclusions.addAll(Arrays.asList(ADMIN_ONLY_PATHS));

        registry.addInterceptor(authTokenInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns(exclusions);

        registry.addInterceptor(adminTokenInterceptor)
                .addPathPatterns(ADMIN_ONLY_PATHS)
                .order(1);
    }

}
