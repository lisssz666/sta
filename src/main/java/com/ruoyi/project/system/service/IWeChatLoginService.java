package com.ruoyi.project.system.service;

import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.system.domain.SysUser;
import org.springframework.web.multipart.MultipartFile;

/**
 * 微信登录服务接口
 */
public interface IWeChatLoginService {

    /**
     * 微信登录
     *
     * @param code         微信登录code
     * @param encryptedData 加密数据
     * @param iv           加密向量
     * @return 登录结果，包含token和手机号
     * @throws Exception 异常信息
     */
    AjaxResult weChatLogin(String code, String encryptedData, String iv) throws Exception;

    /**
     * 微信 code 登录：仅凭 code 获取 openid，openid 作为用户唯一凭证
     *
     * @param code  微信登录code
     * @param phone 前端传来的手机号（可为空）：手机号作为账号，并随机生成初始密码
     * @return 登录结果，包含token、用户信息、会员状态及有效期
     * @throws Exception 异常信息
     */
    AjaxResult codeLogin(String code, String phone) throws Exception;

    /**
     * 修改当前登录用户信息（支持头像文件上传）
     *
     * @param userId     当前登录用户ID（由 Controller 从 token 解析后传入）
     * @param user       用户信息（nickName、userName、phonenumber、sex、email 等，按非空更新）
     * @param avatarFile 头像文件（可为空）
     * @return 修改后的用户信息
     * @throws Exception 异常信息
     */
    AjaxResult updateUserInfo(Long userId, SysUser user, MultipartFile avatarFile) throws Exception;

    /**
     * 获取当前登录用户信息（含会员状态、到期时间、答题进度）
     *
     * @param userId 当前登录用户ID（由 Controller 从 token 解析后传入）
     * @return 用户信息
     * @throws Exception 异常信息
     */
    AjaxResult getUserInfo(Long userId) throws Exception;
}