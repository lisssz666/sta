package com.ruoyi.project.system.controller;

import com.alibaba.fastjson.JSON;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.TokenUtil;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.system.service.IWeChatLoginService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;

/**
 * 微信登录控制器
 */
@RestController
@RequestMapping("/wechat")
public class WeChatLoginController {

    private static final Logger log = LoggerFactory.getLogger(WeChatLoginController.class);

    @Autowired
    private IWeChatLoginService weChatLoginService;

    /**
     * 微信登录
     *
     * @param params 包含code、encryptedData、iv的JSON对象
     * @return 登录结果，包含token和手机号
     */
    @PostMapping("/login")
    public AjaxResult weChatLogin(@RequestBody Map<String, String> params) {
        String code = params.get("code");
        String encryptedData = params.get("encryptedData");
        String iv = params.get("iv");

        if (code == null || code.isEmpty()) {
            return AjaxResult.error("参数code不能为空");
        }
        if (encryptedData == null || encryptedData.isEmpty()) {
            return AjaxResult.error("参数encryptedData不能为空");
        }
        if (iv == null || iv.isEmpty()) {
            return AjaxResult.error("参数iv不能为空");
        }

        try {
            return weChatLoginService.weChatLogin(code, encryptedData, iv);
        } catch (Exception e) {
            return AjaxResult.error("微信登录失败: " + e.getMessage());
        }
    }

    /**
     * 微信 code 登录（仅需前端传来的 code，可选传手机号作为账号）
     *
     * @param params 包含 code、phone（可选）的 JSON 对象
     * @return 登录结果，包含 token、用户信息（含账号密码）、会员状态及有效期
     */
    @PostMapping("/codeLogin")
    public AjaxResult codeLogin(@RequestBody Map<String, String> params) {
        String code = params.get("code");
        // 手机号：兼容 phone / phonenumber 两种参数名，作为账号并生成初始密码
        String phone = StringUtils.isNotEmpty(params.get("phone")) ? params.get("phone") : params.get("phonenumber");

        if (code == null || code.isEmpty()) {
            return AjaxResult.error("参数code不能为空");
        }

        try {
            return weChatLoginService.codeLogin(code, phone);
        } catch (Exception e) {
            return AjaxResult.error("微信登录失败: " + e.getMessage());
        }
    }

    /**
     * 修改用户信息（支持头像文件上传）
     * 兼容两种入参方式：
     *   1. application/json body（改昵称/手机号等）
     *   2. multipart/form-data（同时传头像文件，用户字段作为表单字段）
     * 前端需带 token
     *
     * @param avatarFile 头像文件，参数名 avatarFile（兼容 file）
     * @param file       头像文件兼容参数
     * @param request    HttpServletRequest，取参 + 兜底解析 token
     * @return 修改后的用户信息
     */
    @PostMapping("/updateUserInfo")
    public AjaxResult updateUserInfo(@RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
                                     @RequestParam(value = "file", required = false) MultipartFile file,
                                     HttpServletRequest request) {
        // 1. 从 token 解析 userId（优先 SecurityContext，兜底手动解析 Authorization 头）
        Long userId = resolveUserId(request);
        if (userId == null) {
            log.warn("updateUserInfo - 未登录，token 解析失败");
            return AjaxResult.error(401, "请先登录");
        }
        // 2. 取参：JSON body 解析，否则取表单字段（兼容 multipart 上传头像）
        Map<String, String> params = extractParams(request);
        // 3. 从 params 构造 SysUser（只填非空字段，其余由 Service 按非空更新）
        SysUser user = new SysUser();
        user.setNickName(params.get("nickName"));
        user.setUserName(params.get("userName"));
        user.setPhonenumber(params.get("phonenumber"));
        user.setSex(params.get("sex"));
        user.setEmail(params.get("email"));
        // 4. 取头像文件
        MultipartFile upload = (avatarFile != null && !avatarFile.isEmpty()) ? avatarFile : file;
        log.info("updateUserInfo - token 解析成功，userId={}, nickName={}, userName={}, hasAvatar={}",
                userId, user.getNickName(), user.getUserName(), upload != null);
        // 5. 传给 Service（userId 从 token 来，不信任前端）
        try {
            AjaxResult result = weChatLoginService.updateUserInfo(userId, user, upload);
            log.info("updateUserInfo - 修改完成，userId={}", userId);
            return result;
        } catch (Exception e) {
            log.error("updateUserInfo - 修改失败，userId={}", userId, e);
            return AjaxResult.error("修改用户信息失败: " + e.getMessage());
        }
    }

    /**
     * 从请求中提取用户信息参数：
     * Content-Type 为 application/json 时解析 body，否则取表单/query 字段（兼容 multipart）
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> extractParams(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType != null && contentType.contains("application/json")) {
            try {
                StringBuilder sb = new StringBuilder();
                BufferedReader reader = request.getReader();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                if (sb.length() > 0) {
                    return JSON.parseObject(sb.toString(), Map.class);
                }
            } catch (Exception e) {
                log.warn("updateUserInfo - 解析 JSON body 失败", e);
            }
            return new HashMap<>();
        }
        Map<String, String> map = new HashMap<>();
        for (String name : request.getParameterMap().keySet()) {
            map.put(name, request.getParameter(name));
        }
        return map;
    }

    /**
     * 获取当前登录用户信息（含会员状态、到期时间、答题进度）
     * 前端需带 token
     */
    @GetMapping("/getUserInfo")
    public AjaxResult getUserInfo(HttpServletRequest request) {
        Long userId = resolveUserId(request);
        if (userId == null) {
            return AjaxResult.error(401, "请先登录");
        }
        try {
            return weChatLoginService.getUserInfo(userId);
        } catch (Exception e) {
            log.error("getUserInfo - 获取失败，userId={}", userId, e);
            return AjaxResult.error("获取用户信息失败: " + e.getMessage());
        }
    }

    /**
     * 从 token 解析当前登录用户ID：优先 SecurityContext，兜底手动解析 Authorization 头
     */
    private Long resolveUserId(HttpServletRequest request) {
        try {
            return SecurityUtils.getUserId();
        } catch (Exception ignored) {
        }
        String token = getTokenFromHeader(request);
        if (StringUtils.isNotEmpty(token)) {
            try {
                return TokenUtil.getUserIdFromToken(token);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * 从请求头提取 token（去掉 Bearer 前缀）
     */
    private String getTokenFromHeader(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (StringUtils.isNotEmpty(auth) && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        return StringUtils.isNotEmpty(auth) ? auth : request.getHeader("token");
    }

    
}