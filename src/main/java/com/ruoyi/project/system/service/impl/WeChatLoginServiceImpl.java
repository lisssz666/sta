package com.ruoyi.project.system.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.wechat.WeChatLoginUtils;
import com.ruoyi.framework.security.LoginUser;
import com.ruoyi.framework.security.service.TokenService;
import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.system.mapper.SysUserMapper;
import com.ruoyi.project.system.service.ISysUserService;
import com.ruoyi.project.system.service.IWeChatLoginService;
import com.ruoyi.project.mahjong.quiz.mapper.MahjongQuizQuestionMapper;
import com.ruoyi.framework.web.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;

/**
 * 微信登录服务实现类
 */
@Service
public class WeChatLoginServiceImpl implements IWeChatLoginService {

    private static final Logger log = LoggerFactory.getLogger(WeChatLoginServiceImpl.class);

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private WeChatLoginUtils weChatLoginUtils;

    /** 麻将题目 Mapper，用于统计答题进度 */
    @Autowired
    private MahjongQuizQuestionMapper quizQuestionMapper;

    @Autowired
    private HttpServletRequest request;

    /** 会员有效天数（默认30天，可在application.yml中通过common.vipDayRemaining配置） */
    @Value("${common.vipDayRemaining:30}")
    private int vipDayRemaining;

    /** 头像上传目录 */
    @Value("${spring.upload.path}")
    private String uploadPath;

    /** 一天的毫秒数 */
    private static final long MILLIS_DAY = 24 * 60 * 60 * 1000L;

    /**
     * 微信登录
     *
     * @param code         微信登录code
     * @param encryptedData 加密数据
     * @param iv           加密向量
     * @return 登录结果，包含token和手机号
     * @throws Exception 异常信息
     */
    @Override
    @Transactional
    public AjaxResult weChatLogin(String code, String encryptedData, String iv) throws Exception {
        // 1. 调用微信接口获取 openid 和 session_key
        Map<String, String> sessionInfo = weChatLoginUtils.code2Session(code);
        String openid = sessionInfo.get("openid");
        String sessionKey = sessionInfo.get("session_key");
        // 打印 code 和 openid，便于日志排查
        log.info("微信登录 weChatLogin：code={}, openid={}", code, openid);

        // 2. 解密 encryptedData 获取手机号
        JSONObject decryptedData = weChatLoginUtils.decryptEncryptedData(encryptedData, sessionKey, iv);
        String phoneNumber = weChatLoginUtils.getPhoneNumber(decryptedData);

        // 3. 根据手机号或 openid 查询用户
        SysUser user = getUserByPhoneOrOpenid(phoneNumber, openid);

        // 4. 如果用户不存在，创建新用户
        if (user == null) {
            user = createNewUser(phoneNumber, openid);
        } else {
            // 更新用户信息
            updateUserInfo(user, openid);
        }

        // 5. 生成登录凭证（LoginUser 已通过 TokenService 存入 Redis，后续请求凭 token 校验身份）
        LoginUser loginUser = createLoginUser(user);
        String token = tokenService.createToken(loginUser);

        // 6. 返回结果：携带完整用户信息，方便前端展示（如发布约赛后回显发布人）
        AjaxResult result = AjaxResult.success();
        result.put("token", token);
        // ---- 用户信息（登录即保存，前端可直接缓存使用）----
        result.put("userId", user.getUserId());                 // 用户ID（各业务接口用它做数据隔离）
        result.put("userName", user.getUserName());             // 用户名
        result.put("nickName", user.getNickName());             // 昵称
        result.put("phonenumber", user.getPhonenumber());       // 手机号
        result.put("openid", user.getOpenid());                 // 微信openid
        return result;
    }

    /**
     * 微信 code 登录：仅凭 code 获取 openid，openid 作为用户唯一凭证
     *
     * @param code 微信登录code
     * @return 登录结果，包含token、用户信息、会员状态及有效期
     * @throws Exception 异常信息
     */
    @Override
    @Transactional
    public AjaxResult codeLogin(String code) throws Exception {
        // 1. code 换取 openid（openid 即用户唯一凭证）
        Map<String, String> sessionInfo = weChatLoginUtils.code2Session(code);
        String openid = sessionInfo.get("openid");
        // 打印 code 和 openid，便于日志排查
        log.info("微信code登录 codeLogin：code={}, openid={}", code, openid);
        
        if (StringUtils.isEmpty(openid)) {
            throw new Exception("微信未返回openid");
        }

        // 2. 按 openid 查询用户，不存在则自动注册
        SysUser user = userMapper.selectUserByOpenid(openid);
        if (user == null) {
            createUserByOpenid(openid);
            // 重新查询，拿到数据库生成的主键等信息
            user = userMapper.selectUserByOpenid(openid);
        }

        // 3. 生成登录凭证
        LoginUser loginUser = createLoginUser(user);
        String token = tokenService.createToken(loginUser);

        // 4. 组装返回结果
        AjaxResult result = AjaxResult.success();
        result.put("token", token);
        result.put("expireTime", loginUser.getExpireTime());     // token 过期时间（毫秒时间戳）

        // 用户信息
        result.put("userId", user.getUserId());
        result.put("userName", user.getUserName());
        result.put("nickName", user.getNickName());
        result.put("phonenumber", user.getPhonenumber());
        result.put("avatar", user.getAvatar());
        result.put("openid", user.getOpenid());

        // 会员状态与有效期
        // memberVip 兜底为 "0"：历史数据可能为 NULL，避免前端收到 null
        result.put("memberVip", user.getMemberVip() == null ? "0" : user.getMemberVip());
        result.put("vipCreateTime", user.getVipCreateTime());    // 会员开通时间
        fillVipValidInfo(result, user);                          // 会员到期时间、剩余天数
        fillQuizProgress(result, user.getUserId());              // 麻将答题进度
        return result;
    }

    /**
     * 修改当前登录用户信息（支持头像文件上传）
     *
     * @param user       用户信息（按非空字段更新）
     * @param avatarFile 头像文件（可为空）
     * @return 修改后的用户信息
     * @throws Exception 异常信息
     */
    @Override
    @Transactional
    public AjaxResult updateUserInfo(SysUser user, MultipartFile avatarFile) throws Exception {
        // 用户ID取自 token，不信任前端传值，防止越权修改他人资料
        Long userId = SecurityUtils.getUserId();
        SysUser dbUser = userMapper.selectUserById(userId);
        if (dbUser == null) {
            return AjaxResult.error("用户不存在");
        }

        // 用户名：修改时校验唯一性
        if (StringUtils.isNotEmpty(user.getUserName()) && !user.getUserName().equals(dbUser.getUserName())) {
            if (userMapper.checkUserNameUnique(user.getUserName()) > 0) {
                return AjaxResult.error("用户名已存在");
            }
            dbUser.setUserName(user.getUserName());
        }
        // 手机号：修改时校验唯一性
        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !user.getPhonenumber().equals(dbUser.getPhonenumber())) {
            SysUser phoneUser = userMapper.checkPhoneUnique(user.getPhonenumber());
            if (phoneUser != null && !phoneUser.getUserId().equals(userId)) {
                return AjaxResult.error("手机号已被使用");
            }
            dbUser.setPhonenumber(user.getPhonenumber());
        }
        // 其余基础资料：传了才更新
        if (StringUtils.isNotEmpty(user.getNickName())) {
            dbUser.setNickName(user.getNickName());
        }
        if (StringUtils.isNotEmpty(user.getSex())) {
            dbUser.setSex(user.getSex());
        }
        if (StringUtils.isNotEmpty(user.getEmail())) {
            dbUser.setEmail(user.getEmail());
        }

        // 头像文件上传（沿用 FileUploadUtils，库里只存相对路径）
        if (avatarFile != null && !avatarFile.isEmpty()) {
            dbUser.setAvatar(FileUploadUtils.upload(uploadPath, avatarFile));
        }

        dbUser.setUpdateBy("wx");
        dbUser.setUpdateTime(new Date());
        userMapper.updateUser(dbUser);

        // 返回最新用户信息
        AjaxResult result = AjaxResult.success("修改成功");
        result.put("userId", dbUser.getUserId());
        result.put("userName", dbUser.getUserName());
        result.put("nickName", dbUser.getNickName());
        result.put("phonenumber", dbUser.getPhonenumber());
        result.put("sex", dbUser.getSex());
        result.put("email", dbUser.getEmail());
        result.put("avatar", dbUser.getAvatar());
        return result;
    }

    /**
     * 计算会员到期时间与剩余天数，并放入返回结果
     *
     * @param result 返回结果
     * @param user   用户对象
     */
    private void fillVipValidInfo(AjaxResult result, SysUser user) {
        Date vipExpireTime = null;
        long vipDayRemain = 0L;
        // 仅有效会员且存在开通时间时才计算
        if ("1".equals(user.getMemberVip()) && user.getVipCreateTime() != null) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(user.getVipCreateTime());
            calendar.add(Calendar.DAY_OF_YEAR, vipDayRemaining);
            vipExpireTime = calendar.getTime();

            long diff = vipExpireTime.getTime() - System.currentTimeMillis();
            vipDayRemain = diff > 0 ? (long) Math.ceil(diff / (double) MILLIS_DAY) : 0L;
        }
        result.put("vipExpireTime", vipExpireTime);              // 会员到期时间
        result.put("vipDayRemain", vipDayRemain);                // 会员剩余天数
    }

    /**
     * 填充麻将答题进度：做到第几题、题目总数
     *
     * @param result 返回结果
     * @param userId 用户ID
     */
    private void fillQuizProgress(AjaxResult result, Long userId) {
        Map<String, Object> progress = quizQuestionMapper.selectQuizProgress(userId);
        // questionProgress-已答题目数（去重），questionTotal-题目总数
        result.put("questionProgress", progress.get("questionProgress"));
        result.put("questionTotal", progress.get("questionTotal"));
    }

    /**
     * 根据 openid 创建新用户
     *
     * @param openid 微信openid
     */
    private void createUserByOpenid(String openid) {
        // 用 openid 末尾字符生成用户名和昵称，避免重名
        String userSuffix = openid.length() > 8 ? openid.substring(openid.length() - 8) : openid;
        String nickSuffix = openid.length() > 4 ? openid.substring(openid.length() - 4) : openid;

        SysUser user = new SysUser();
        user.setUserName("wx_" + userSuffix);
        user.setNickName("有麻用户" + nickSuffix);
        user.setOpenid(openid);
        user.setPassword(SecurityUtils.encryptPassword("123456")); // 默认密码
        user.setStatus("0"); // 状态正常
        user.setDelFlag("0"); // 未删除
        user.setCreateTime(new Date());
        user.setCreateBy("sys");
        userService.registerUser(user);
    }

    /**
     * 根据手机号或 openid 查询用户
     *
     * @param phoneNumber 手机号
     * @param openid      微信openid
     * @return 用户对象
     */
    private SysUser getUserByPhoneOrOpenid(String phoneNumber, String openid) {
        // 先根据手机号查询
        SysUser phoneUser = userMapper.checkPhoneUnique(phoneNumber);
        if (phoneUser != null) {
            return phoneUser;
        }

        // 再根据 openid 查询
        SysUser openidUser = userMapper.selectUserByOpenid(openid);
        if (openidUser != null) {
            return openidUser;
        }

        return null;
    }

    /**
     * 创建新用户
     *
     * @param phoneNumber 手机号
     * @param openid      微信openid
     * @return 新创建的用户对象
     */
    private SysUser createNewUser(String phoneNumber, String openid) {
        SysUser user = new SysUser();

        // 设置用户信息
        user.setUserName(generateUserName(phoneNumber)); // 生成用户名
        user.setNickName("微信用户" + phoneNumber.substring(7)); // 生成昵称
        user.setPhonenumber(phoneNumber);
        user.setOpenid(openid);
        user.setPassword(SecurityUtils.encryptPassword("123456")); // 默认密码
        user.setStatus("0"); // 状态正常
        user.setDelFlag("0"); // 未删除
        user.setCreateTime(new Date());
        user.setCreateBy("sys");

        // 保存用户
        userService.registerUser(user);

        return user;
    }

    /**
     * 更新用户信息
     *
     * @param user   用户对象
     * @param openid 微信openid
     */
    private void updateUserInfo(SysUser user, String openid) {
        // 如果用户没有 openid，更新 openid
        if (StringUtils.isEmpty(user.getOpenid())) {
            user.setOpenid(openid);
            user.setUpdateTime(new Date());
            user.setUpdateBy("sys");
            userService.updateUser(user);
        }
    }

    /**
     * 生成用户名
     *
     * @param phoneNumber 手机号
     * @return 用户名
     */
    private String generateUserName(String phoneNumber) {
        // 生成用户名：wx_ + 手机号后8位
        return "wx_" + phoneNumber.substring(4);
    }

    /**
     * 创建登录用户对象
     *
     * @param user 用户对象
     * @return 登录用户对象
     */
    private LoginUser createLoginUser(SysUser user) {
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        loginUser.setUserId(user.getUserId());
        loginUser.setDeptId(user.getDeptId());
        // 设置空的权限集合，避免序列化问题
        loginUser.setPermissions(null);
        return loginUser;
    }
}