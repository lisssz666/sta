package com.ruoyi.framework.security.filter;

import com.ruoyi.framework.security.LoginUser;
import com.ruoyi.framework.security.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;

/**
 * JWT 认证过滤器
 *
 * 作用：从请求头（默认 Authorization: Bearer xxx）解析 token，
 *      反查出 LoginUser 并放入 SecurityContext，
 *      之后 SecurityUtils.getUserId() 就能拿到当前登录用户。
 *
 * 注意：token 无效/未携带时静默放行，由具体接口自行判断是否必须登录
 *      （查询接口可匿名访问，写接口内部调 SecurityUtils.getUserId() 会抛 401）。
 */
@Component
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter {

    @Autowired
    private TokenService tokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        LoginUser loginUser = tokenService.getLoginUser(request);
        // 已登录且当前上下文尚未认证时才设置，避免重复覆盖
        if (loginUser != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // token 剩余不足 20 分钟时自动续期
            tokenService.verifyToken(loginUser);
            // 本项目未做接口级权限校验，authorities 传空集合
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        chain.doFilter(request, response);
    }
}
