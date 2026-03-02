package com.cy.user.utils;

import cn.hutool.core.exceptions.ValidateException;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTValidator;
import cn.hutool.jwt.signers.JWTSigner;
import cn.hutool.jwt.signers.JWTSignerUtil;
import com.cy.common.exception.UnauthorizedException;
import com.cy.user.config.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.security.KeyPair;
import java.time.Duration;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Component
@EnableConfigurationProperties(JwtProperties.class)
public class JwtTool {
    JwtProperties jwtProperties = new JwtProperties();

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    private final JWTSigner jwtSigner;

    // Redis token前缀
    private static final String REDIS_TOKEN_KEY_PREFIX = "USER_TOKEN_";
    private final long JWT_BASE_EXPIRE_DAYS = jwtProperties.getTokenTTL().toMinutes();
    private static final long REDIS_EXPIRE_MINUTES = 30;

    public JwtTool(KeyPair keyPair) {
        this.jwtSigner = JWTSignerUtil.createSigner("rs256", keyPair);
    }

    /**
     * 创建token：JWT设长过期时间，Redis设业务有效期
     */
    public String createToken(Long userId) {
        long jwtExpireMillis = JWT_BASE_EXPIRE_DAYS * 24 * 60 * 60 * 1000L;
        String token = JWT.create()
                .setPayload("user", userId)
                .setExpiresAt(new Date(System.currentTimeMillis() + jwtExpireMillis))
                .setSigner(jwtSigner)
                .sign();

        // 2. Redis设30分钟业务有效期
        String redisKey = REDIS_TOKEN_KEY_PREFIX + userId;
        redisTemplate.opsForValue().set(redisKey, token, REDIS_EXPIRE_MINUTES, TimeUnit.MINUTES);

        return token;
    }

    /**
     * 解析token：跳过JWT自身过期校验，以Redis过期时间为准
     */
    public Long parseToken(String token) {
        // 1. 基础校验
        if (token == null || token.trim().isEmpty()) {
            throw new UnauthorizedException("未登录");
        }

        // 2. 解析并校验JWT签名（只验签名，不验过期）
        JWT jwt;
        try {
            jwt = JWT.of(token).setSigner(jwtSigner);
        } catch (Exception e) {
            throw new UnauthorizedException("无效的token", e);
        }
        if (!jwt.verify()) {
            throw new UnauthorizedException("无效的token：签名验证失败");
        }

        // 3. 解析用户ID
        Object userPayload = jwt.getPayload("user");
        if (userPayload == null) {
            throw new UnauthorizedException("无效的token：无用户信息");
        }
        Long userId;
        try {
            userId = Long.valueOf(userPayload.toString());
        } catch (RuntimeException e) {
            throw new UnauthorizedException("无效的token：用户ID格式错误", e);
        }

        // 4. 核心：校验Redis中token是否存在（Redis不存在=过期/失效）
        String redisKey = REDIS_TOKEN_KEY_PREFIX + userId;
        String storedToken = (String) redisTemplate.opsForValue().get(redisKey);
        if (storedToken == null) {
            throw new UnauthorizedException("token已过期，请重新登录");
        }
        if (!storedToken.equals(token)) {
            throw new UnauthorizedException("token已失效（已登出/被篡改）");
        }

        // 5. 兜底校验：JWT自身是否超7天终极过期（防止Redis数据丢失）
        try {
            JWTValidator.of(jwt).validateDate();
        } catch (ValidateException e) {
            // JWT超7天，强制失效
            redisTemplate.delete(redisKey);
            throw new UnauthorizedException("token已过期，请重新登录");
        }

        return userId;
    }

    /**
     * 注销token：删除Redis中的token
     */
    public void invalidateToken(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        String redisKey = REDIS_TOKEN_KEY_PREFIX + userId;
        redisTemplate.delete(redisKey);
    }

    /**
     * token续期：仅刷新Redis过期时间（核心解决你的问题）
     */
    public void refreshToken(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        String tokenKey = REDIS_TOKEN_KEY_PREFIX + userId;
        // 刷新Redis过期时间为30分钟（和业务有效期一致）
        Boolean refreshSuccess = redisTemplate.expire(tokenKey, REDIS_EXPIRE_MINUTES, TimeUnit.MINUTES);
        if (Boolean.FALSE.equals(refreshSuccess)) {
            throw new UnauthorizedException("token不存在，无法续期");
        }
    }

    // 可选：对外暴露业务有效期配置（方便网关使用）
    public long getRedisExpireMinutes() {
        return REDIS_EXPIRE_MINUTES;
    }
}