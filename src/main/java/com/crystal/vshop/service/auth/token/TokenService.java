package com.crystal.vshop.service.auth.token;

import com.crystal.vshop.repository.auth.IAuthTokenRepository;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Date;

/**
 * 令牌业务服务（JWT + Redis 双令牌）
 * <p>
 * accessToken：JWT（HMAC256，无状态可验签，30 分钟）；
 * refreshToken：不透明随机串（Redis 白名单，7 天，旋转续期——用后即删发新对）。
 * 双保险：拦截器先验 JWT 签名/过期，再查 Redis 登录态（登出/踢下线立即失效）。
 */
@Slf4j
@Service
public class TokenService {

    /** JWT 载荷：业务用户ID */
    private static final String CLAIM_USER_ID = "userId";

    /** 刷新令牌长度（字节） */
    private static final int REFRESH_TOKEN_BYTES = 32;

    private final Algorithm algorithm;
    private final JWTVerifier jwtVerifier;
    private final SecureRandom secureRandom = new SecureRandom();

    @Resource
    private IAuthTokenRepository authTokenRepository;

    @Value("${auth.jwt.access-token-expire-minutes:30}")
    private long accessTokenExpireMinutes;

    @Value("${auth.jwt.refresh-token-expire-days:7}")
    private long refreshTokenExpireDays;

    public TokenService(@Value("${auth.jwt.secret}") String secret) {
        // 空密钥防护：各环境在 application-{profile}.yml 或环境变量提供 AUTH_JWT_SECRET，
        // 缺失/为空时拒绝启动，避免生产环境以空密钥签发令牌
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalArgumentException("JWT 密钥缺失：请在环境配置中提供 AUTH_JWT_SECRET");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.jwtVerifier = JWT.require(algorithm).build();
    }

    /**
     * 签发双令牌并写入 Redis 登录态
     */
    public AuthTokenEntity issueToken(UserModel user) {
        Date accessTokenExpire = expireDate(accessTokenExpireMinutes * 60 * 1000);
        Date refreshTokenExpire = expireDate(refreshTokenExpireDays * 24 * 60 * 60 * 1000);

        // 1. 签发 JWT
        String accessToken = JWT.create()
                .withClaim(CLAIM_USER_ID, user.getUserId())
                .withIssuedAt(new Date())
                .withExpiresAt(accessTokenExpire)
                .sign(algorithm);

        // 2. 不透明刷新令牌
        String refreshToken = generateRefreshToken();

        // 3. Redis 登录态 + 白名单
        authTokenRepository.saveAccessToken(user.getUserId(), accessToken, accessTokenExpireMinutes);
        authTokenRepository.saveRefreshToken(user.getUserId(), refreshToken, refreshTokenExpireDays);

        log.info("令牌签发完成. userId={} accessTokenExpire={}", user.getUserId(), accessTokenExpire);
        return AuthTokenEntity.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .accessToken(accessToken)
                .accessTokenExpire(accessTokenExpire)
                .refreshToken(refreshToken)
                .refreshTokenExpire(refreshTokenExpire)
                .build();
    }

    /**
     * 刷新令牌（旋转续期）：旧 refresh 作废，签发新令牌对
     */
    public AuthTokenEntity refreshToken(String refreshToken) {
        // 1. 白名单校验
        String userId = authTokenRepository.queryUserIdByRefreshToken(refreshToken);
        if (userId == null) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), ResponseCode.AUTH_TOKEN_INVALID.getInfo());
        }

        // 2. 旋转：旧值作废
        authTokenRepository.removeRefreshToken(userId, refreshToken);

        // 3. 重新签发
        return issueToken(UserModel.builder().userId(userId).build());
    }

    /**
     * 校验访问令牌：验签 + 过期 + Redis 登录态
     *
     * @return 业务用户ID
     */
    public String validateAccessToken(String accessToken) {
        // 1. JWT 验签与过期
        DecodedJWT jwt;
        try {
            jwt = jwtVerifier.verify(accessToken);
        } catch (TokenExpiredException e) {
            throw new AppException(ResponseCode.AUTH_TOKEN_EXPIRED.getCode(), ResponseCode.AUTH_TOKEN_EXPIRED.getInfo());
        } catch (Exception e) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), ResponseCode.AUTH_TOKEN_INVALID.getInfo());
        }

        // 2. Redis 登录态（登出/踢下线立即失效）
        String userId = jwt.getClaim(CLAIM_USER_ID).asString();
        String loginStateUserId = authTokenRepository.queryUserIdByAccessToken(accessToken);
        if (loginStateUserId == null || !loginStateUserId.equals(userId)) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), ResponseCode.AUTH_TOKEN_INVALID.getInfo());
        }
        return userId;
    }

    /**
     * 登出：删除当前令牌登录态与刷新白名单
     */
    public void logout(String accessToken) {
        String userId;
        try {
            userId = jwtVerifier.verify(accessToken).getClaim(CLAIM_USER_ID).asString();
        } catch (Exception e) {
            // 已过期/伪造令牌无需清理，直接视为登出成功
            log.info("登出时令牌已无效，跳过清理");
            return;
        }
        authTokenRepository.removeAccessToken(userId, accessToken);
        log.info("用户登出完成. userId={}", userId);
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 32 字节安全随机串（十六进制 64 字符）
     */
    private String generateRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(REFRESH_TOKEN_BYTES * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private Date expireDate(long millis) {
        return new Date(System.currentTimeMillis() + millis);
    }

}
