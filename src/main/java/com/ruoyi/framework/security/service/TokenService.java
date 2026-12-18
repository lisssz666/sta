package com.ruoyi.framework.security.service;

import com.alibaba.fastjson.JSON;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.IdUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.AddressUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.redis.RedisCache;
import com.ruoyi.framework.security.LoginUser;
import eu.bitwalker.useragentutils.UserAgent;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * token验证处理
 *
 * 缓存链路：
 *   createToken → refreshToken → 写缓存(Redis 或 本地 Map)
 *   getLoginUser → 解析 JWT 拿 uuid → 查缓存拿 LoginUser
 *   delLoginUser → 删缓存
 *
 * @author ruoyi
 */
@Component
public class TokenService {

    // 是否启用了redis（yml: spring.redis.enabled）
    @Value("${spring.redis.enabled}")
    private boolean enabledRedis;

    // 令牌自定义标识（默认 Authorization）
    @Value("${token.header}")
    private String header;

    // 令牌秘钥
    @Value("${token.secret}")
    private String secret;

    // 令牌有效期（分钟，对应 token.expireTime）
    @Value("${token.expireTime}")
    private int expireTime;

    protected static final long MILLIS_SECOND = 1000;
    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;
    /** 续期阈值：剩余有效期不足1天时自动续期 */
    private static final long MILLIS_REFRESH_THRESHOLD = 24 * 60 * MILLIS_MINUTE;

    @Autowired
    private RedisCache redisCache;

    /** 未启用 Redis 时的本地缓存兜底：key=userKey, value=带过期时间的 LoginUser */
    private static final Map<String, LocalCacheEntry> LOCAL_CACHE = new ConcurrentHashMap<>();

    /** 本地缓存条目（含 LoginUser 和过期时间戳） */
    private static class LocalCacheEntry {
        final LoginUser loginUser;
        final long expireAt;
        LocalCacheEntry(LoginUser lu, long expireAt) {
            this.loginUser = lu;
            this.expireAt = expireAt;
        }
        boolean isExpired() {
            return System.currentTimeMillis() >= expireAt;
        }
    }

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request) {
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) {
            return null;
        }
        try {
            Claims claims = parseToken(token);
            // JWT 中只存了 uuid（LoginUser 的 Redis key 后缀）
            String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
            String userKey = getTokenKey(uuid);
            // 从缓存反查 LoginUser
            if (enabledRedis) {
                return redisCache.getCacheObject(userKey);
            } else {
                LocalCacheEntry entry = LOCAL_CACHE.get(userKey);
                if (entry == null || entry.isExpired()) {
                    LOCAL_CACHE.remove(userKey);
                    return null;
                }
                return entry.loginUser;
            }
        } catch (Exception e) {
            // token 过期 / 签名错误等，静默返回 null 让上层处理
            return null;
        }
    }

    /**
     * 设置用户身份信息（刷新缓存）
     */
    public void setLoginUser(LoginUser loginUser) {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除用户身份信息
     */
    public void delLoginUser(String token) {
        if (StringUtils.isEmpty(token)) {
            return;
        }
        String userKey = getTokenKey(token);
        if (enabledRedis) {
            redisCache.deleteObject(userKey);
        } else {
            LOCAL_CACHE.remove(userKey);
        }
    }

    /**
     * 创建令牌
     *
     * 流程：生成 uuid → 写入 LoginUser 到缓存 → JWT claims 只存 uuid
     *
     * @param loginUser 用户信息
     * @return 令牌
     */
    public String createToken(LoginUser loginUser) {
        String token = IdUtils.fastUUID();
        loginUser.setToken(token);
        // 设置用户代理信息（IP/浏览器/OS）
        setUserAgent(loginUser);
        // 关键：把 LoginUser 写入缓存，后续 getLoginUser 才能反查
        refreshToken(loginUser);

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        return createToken(claims);
    }

    /**
     * 验证令牌有效期，剩余不足1天时自动刷新缓存（活跃用户持续续期）
     */
    public void verifyToken(LoginUser loginUser) {
        long expireAt = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireAt - currentTime <= MILLIS_REFRESH_THRESHOLD) {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期（核心缓存写入方法）
     *
     * 之前此方法存在的问题：计算了 userKey 但从未写入任何缓存介质，
     * 导致 getLoginUser 按 uuid 查缓存永远返回 null —— 登录状态丢失。
     */
    public void refreshToken(LoginUser loginUser) {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        String userKey = getTokenKey(loginUser.getToken());

        if (enabledRedis) {
            redisCache.setCacheObject(userKey, loginUser, expireTime, TimeUnit.MINUTES);
        } else {
            // 本地兜底：ConcurrentHashMap + 过期时间戳
            LOCAL_CACHE.put(userKey, new LocalCacheEntry(loginUser, loginUser.getExpireTime()));
        }
    }

    /**
     * 设置用户代理信息（IP/浏览器/OS）
     */
    public void setUserAgent(LoginUser loginUser) {
        try {
            HttpServletRequest request = ServletUtils.getRequest();
            if (request != null) {
                UserAgent userAgent = UserAgent.parseUserAgentString(request.getHeader("User-Agent"));
                String ip = IpUtils.getIpAddr(request);
                loginUser.setIpaddr(ip);
                loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
                loginUser.setBrowser(userAgent.getBrowser().getName());
                loginUser.setOs(userAgent.getOperatingSystem().getName());
            }
        } catch (Exception e) {
            // 忽略异常，确保即使没有请求上下文也能正常创建 token
        }
    }

    /** 从 claims 生成 JWT */
    private String createToken(Map<String, Object> claims) {
        return Jwts.builder()
                .setClaims(claims)
                .signWith(SignatureAlgorithm.HS512, secret)
                .compact();
    }

    /** 从 JWT 解析 claims */
    private Claims parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从令牌中获取用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 从请求头提取 token（自动去掉 Bearer 前缀）
     */
    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX)) {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    /** 生成缓存 key：login_tokens:{uuid} */
    private String getTokenKey(String uuid) {
        return Constants.LOGIN_TOKEN_KEY + uuid;
    }
}
