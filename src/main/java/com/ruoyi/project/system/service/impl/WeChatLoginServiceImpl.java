package com.ruoyi.project.system.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.utils.DateUtils;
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
import com.ruoyi.project.mahjong.vip.domain.MahjongVipOrder;
import com.ruoyi.project.mahjong.vip.mapper.MahjongVipOrderMapper;
import com.ruoyi.framework.web.domain.AjaxResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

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

    /** 会员订单 Mapper，用于判断用户已购套餐 */
    @Autowired
    private MahjongVipOrderMapper vipOrderMapper;

    @Autowired
    private HttpServletRequest request;

    @Value("${spring.upload.server}")
    private String server;

    /** 会员有效天数（默认30天，可在application.yml中通过common.vipDayRemaining配置） */
    @Value("${common.vipDayRemaining:30}")
    private int vipDayRemaining;

    /** 头像上传目录 */
    @Value("${spring.upload.path}")
    private String uploadPath;

    /** 一天的毫秒数 */
    private static final long MILLIS_DAY = 24 * 60 * 60 * 1000L;

    /** 会员套餐卡片：{标题, 优惠价, 现价, 单价, 天数} */
    private static final String[][] CARD_DATA = {
            {"周财运加成卡", "6.88", "8.88", "0.98", "7"},
            {"半月财运加成卡", "8.88", "12.88", "0.59", "15"},
            {"月财运加成卡", "18.88", "20.88", "0.62", "30"},
            {"季财运加成卡", "38.88", "43.88", "0.43", "90"},
            {"半年财运加成卡", "58.88", "68.88", "0.32", "180"}
    };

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
     * @param code  微信登录code
     * @param phone 前端传来的手机号（可为空）：手机号作为账号，并随机生成初始密码
     * @return 登录结果，包含token、用户信息、会员状态及有效期
     * @throws Exception 异常信息
     */
    @Override
    @Transactional
    public AjaxResult codeLogin(String code, String phone) throws Exception {
        // 1. code 换取 openid（openid 即用户唯一凭证）
        Map<String, String> sessionInfo = weChatLoginUtils.code2Session(code);
        String openid = sessionInfo.get("openid");
        // 打印 code 和 openid，便于日志排查
        log.info("微信code登录 codeLogin：code={}, openid={}, phone={}", code, openid, phone);
        
        if (StringUtils.isEmpty(openid)) {
            throw new Exception("微信未返回openid");
        }

        // 2. 按 openid 查询用户，不存在则自动注册
        SysUser user = userMapper.selectUserByOpenid(openid);
        if (user == null) {
            createUserByOpenid(openid, phone);
            // 重新查询，拿到数据库生成的主键等信息
            user = userMapper.selectUserByOpenid(openid);
        } else if (StringUtils.isNotEmpty(phone) && StringUtils.isEmpty(user.getLoginPassword())) {
            // 老用户首次传手机号：手机号作为账号，生成初始密码
            bindPhoneAccount(user, phone);
        }

        // 3. 生成登录凭证
        LoginUser loginUser = createLoginUser(user);
        String token = tokenService.createToken(loginUser);

        // 4. 组装返回结果
        AjaxResult result = AjaxResult.success();
        result.put("token", token);
        result.put("expireTime", loginUser.getExpireTime());     // token 过期时间（毫秒时间戳）
        fillUserInfo(result, user);                              // 用户信息 + 会员 + 答题进度
        return result;
    }

    /**
     * 获取当前登录用户信息（含会员状态、到期时间、答题进度）
     *
     * @param userId 当前登录用户ID
     * @return 用户信息
     */
    @Override
    public AjaxResult getUserInfo(Long userId) throws Exception {
        if (userId == null) {
            return AjaxResult.error("请先登录");
        }
        SysUser user = userMapper.selectUserById(userId);
        if (user == null) {
            return AjaxResult.error("用户不存在");
        }
        AjaxResult result = AjaxResult.success();
        fillUserInfo(result, user);
        return result;
    }

    /**
     * 组装用户信息（基本资料 + 会员状态/到期 + 答题进度），登录与查询接口共用
     */
    private void fillUserInfo(AjaxResult result, SysUser user) {
        result.put("userId", user.getUserId());
        result.put("userName", user.getUserName());
        result.put("nickName", user.getNickName());
        result.put("phonenumber", user.getPhonenumber());
        result.put("avatar", toAvatarUrl(user.getAvatar()));
        result.put("sex", user.getSex());
        result.put("email", user.getEmail());
        result.put("openid", user.getOpenid());
        // 账号密码：手机号注册用户可直接用 账号(userName) + 该密码 登录
        result.put("password", user.getLoginPassword());
        // memberVip 兜底为 0：历史数据可能为 NULL，避免前端收到 null
        result.put("memberVip", user.getMemberVip() == null ? 0 : user.getMemberVip());
        result.put("vipCreateTime", formatDate(user.getVipCreateTime()));
        fillVipValidInfo(result, user);      // 会员到期时间、剩余天数
        fillQuizProgress(result, user.getUserId());  // 麻将答题进度
        result.put("cardList", buildCardList(user.getUserId()));  // 会员套餐卡片
    }

    /**
     * 组装会员套餐卡片：按用户最近一笔已支付订单的天数标记选中套餐
     */
    private List<Map<String, Object>> buildCardList(Long userId) {
        MahjongVipOrder lastPaidOrder = vipOrderMapper.selectOne(new LambdaQueryWrapper<MahjongVipOrder>()
                .eq(MahjongVipOrder::getUserId, userId)
                .eq(MahjongVipOrder::getPayStatus, MahjongVipOrder.STATUS_PAID)
                .orderByDesc(MahjongVipOrder::getId)
                .last("limit 1"));
        Integer boughtDays = lastPaidOrder == null ? null : lastPaidOrder.getVipDays();

        List<Map<String, Object>> cards = new ArrayList<>(CARD_DATA.length);
        for (String[] data : CARD_DATA) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("title", data[0]);
            card.put("disPrice", data[1]);
            card.put("nowPrice", data[2]);
            card.put("unitPrice", data[3]);
            // 标记是否选中：与最近一笔已支付订单的天数匹配
            card.put("isSelect", boughtDays != null && boughtDays == Integer.parseInt(data[4])); 
            cards.add(card);
        }
        return cards;
    }

    /**
     * 头像路径转完整访问地址 
     */
    private String toAvatarUrl(String avatar) {
        if (StringUtils.isEmpty(avatar) || avatar.startsWith("http")) {
            return avatar;
        }
        return server + avatar;
    }

    /**
     * 日期格式化为 yyyy-MM-dd 字符串
     */
    private String formatDate(Date date) {
        return date == null ? null : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD, date);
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
    public AjaxResult updateUserInfo(Long userId, SysUser user, MultipartFile avatarFile) throws Exception {
        // userId 由 Controller 从 token 解析后传入，这里直接使用
        if (userId == null) {
            return AjaxResult.error("请先登录");
        }
        log.info("updateUserInfo - 开始处理，userId={}, nickName={}, userName={}", userId, user.getNickName(), user.getUserName());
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
        result.put("avatar", toAvatarUrl(dbUser.getAvatar()));
        return result;
    }

    /**
     * 计算会员到期时间与剩余天数，并放入返回结果
     *
     * @param result 返回结果
     * @param user   用户对象
     */
    private void fillVipValidInfo(AjaxResult result, SysUser user) {
        // 优先使用支付开通时写入的真实到期时间，兼容历史仅有开通时间的数据
        Date vipExpireTime = user.getVipExpireTime();
        long vipDayRemain = 0L;
        if (Integer.valueOf(1).equals(user.getMemberVip())) {
            if (vipExpireTime == null && user.getVipCreateTime() != null) {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(user.getVipCreateTime());
                calendar.add(Calendar.DAY_OF_YEAR, vipDayRemaining);
                vipExpireTime = calendar.getTime();
            }
            if (vipExpireTime != null) {
                long diff = vipExpireTime.getTime() - System.currentTimeMillis();
                vipDayRemain = diff > 0 ? (long) Math.ceil(diff / (double) MILLIS_DAY) : 0L;
            }
        }
        result.put("vipExpireTime", formatDate(vipExpireTime));    // 会员到期时间（yyyy-MM-dd）
        result.put("vipDayRemain", vipDayRemain);                  // 会员剩余天数
    }

    /**
     * 填充麻将答题进度：按题目类型（1-红中拆搭，2-全国通用）分别返回已答数和总数
     *
     * @param result 返回结果
     * @param userId 用户ID
     */
    private void fillQuizProgress(AjaxResult result, Long userId) {
        for (Map<String, Object> row : quizQuestionMapper.selectQuizProgress(userId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questionProgress", row.get("questionProgress"));
            item.put("questionTotal", row.get("questionTotal"));
            result.put("quizProgressType" + row.get("quizType"), item);
        }
    }

    /**
     * 根据 openid 创建新用户
     *
     * @param openid 微信openid
     */
    private void createUserByOpenid(String openid, String phone) {
        // 用 openid 末尾字符生成用户名和昵称，避免重名
        String userSuffix = openid.length() > 8 ? openid.substring(openid.length() - 8) : openid;
        String nickSuffix = openid.length() > 4 ? openid.substring(openid.length() - 4) : openid;
        boolean hasPhone = StringUtils.isNotEmpty(phone);

        SysUser user = new SysUser();
        // 传了手机号：手机号作为账号；没传则沿用 wx_ 账号
        user.setUserName(hasPhone ? phone : "wx_" + userSuffix);
        user.setNickName("有麻用户" + nickSuffix);
        user.setPhonenumber(hasPhone ? phone : null);
        user.setOpenid(openid);
        // 传了手机号时随机生成简单密码，作为账号密码登录使用
        String plainPassword = hasPhone ? randomPassword() : "123456";
        user.setPassword(SecurityUtils.encryptPassword(plainPassword));
        user.setLoginPassword(hasPhone ? plainPassword : null);
        user.setStatus("0"); // 状态正常
        user.setDelFlag("0"); // 未删除
        user.setCreateTime(new Date());
        user.setCreateBy("sys");
        userService.registerUser(user);
    }

    /**
     * 老用户绑定手机号：手机号作为账号，并生成初始密码（手机号被占用时保持不变）
     */
    private void bindPhoneAccount(SysUser user, String phone) {
        SysUser phoneUser = userMapper.checkPhoneUnique(phone);
        if ((phoneUser != null && !phoneUser.getUserId().equals(user.getUserId()))
                || userMapper.checkUserNameUnique(phone) > 0) {
            return;
        }
        String plainPassword = randomPassword();
        user.setUserName(phone);
        user.setPhonenumber(phone);
        user.setPassword(SecurityUtils.encryptPassword(plainPassword));
        user.setLoginPassword(plainPassword);
        user.setUpdateTime(new Date());
        userMapper.updateUser(user);
    }

    /**
     * 生成 6 位数字初始密码（简单好记）
     */
    private String randomPassword() {
        return String.format("%06d", new Random().nextInt(1000000));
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