package com.ruoyi.project.system.controller;

import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.system.service.IWeChatLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 微信登录控制器
 */
@RestController
@RequestMapping("/wechat")
public class WeChatLoginController {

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
     * 微信 code 登录（仅需前端传来的 code）
     *
     * @param params 仅包含 code 的 JSON 对象
     * @return 登录结果，包含 token、用户信息、会员状态及有效期
     */
    @PostMapping("/codeLogin")
    public AjaxResult codeLogin(@RequestBody Map<String, String> params) {
        String code = params.get("code");

        if (code == null || code.isEmpty()) {
            return AjaxResult.error("参数code不能为空");
        }

        try {
            return weChatLoginService.codeLogin(code);
        } catch (Exception e) {
            return AjaxResult.error("微信登录失败: " + e.getMessage());
        }
    }

    /**
     * 修改用户信息（支持头像文件上传，multipart/form-data）
     *
     * @param user       用户信息，表单字段与 SysUser 同名（nickName、userName、phonenumber、sex、email）
     * @param avatarFile 头像文件，参数名 avatarFile（兼容 file）
     * @param file       头像文件兼容参数
     * @return 修改后的用户信息
     */
    @PostMapping("/updateUserInfo")
    public AjaxResult updateUserInfo(SysUser user,
                                     @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
                                     @RequestParam(value = "file", required = false) MultipartFile file) {
        // 两个参数名都支持，取到哪个用哪个
        MultipartFile upload = (avatarFile != null && !avatarFile.isEmpty()) ? avatarFile : file;
        try {
            return weChatLoginService.updateUserInfo(user, upload);
        } catch (Exception e) {
            return AjaxResult.error("修改用户信息失败: " + e.getMessage());
        }
    }
}