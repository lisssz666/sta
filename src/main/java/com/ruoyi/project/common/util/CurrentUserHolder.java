package com.ruoyi.project.common.util;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.security.LoginUser;
import com.ruoyi.framework.security.service.TokenService;
import com.ruoyi.project.system.domain.SysUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;

/**
 * 当前登录用户工具（账号校验统一入口）
 *
 * 微信小程序每次请求需在请求头携带登录时返回的 token：
 *   Authorization: Bearer {token}
 * 通过 TokenService 从 token 解析出 LoginUser（Redis 中保存的用户信息），
 * 供各业务接口做账号校验和数据隔离。
 */
@Component
public class CurrentUserHolder {

    @Autowired
    private TokenService tokenService;

    /**
     * 获取当前登录用户（不强制）
     *
     * @param request 当前请求
     * @return 登录用户对象，未登录/token失效时返回 null
     */
    public LoginUser getLoginUserOrNull(HttpServletRequest request) {
        return tokenService.getLoginUser(request);
    }

    /**
     * 强制校验登录状态，未登录直接抛出异常
     *
     * @param request 当前请求
     * @return 当前登录的 SysUser
     * @throws ServiceException 未登录或 token 失效时抛出
     */
    public SysUser requireLogin(HttpServletRequest request) {
        LoginUser loginUser = getLoginUserOrNull(request);
        if (loginUser == null || loginUser.getUser() == null) {
            throw new ServiceException("请先登录");
        }
        return loginUser.getUser();
    }

    /**
     * 强制校验登录并返回当前用户ID
     */
    public Long requireUserId(HttpServletRequest request) {
        return requireLogin(request).getUserId();
    }
}
