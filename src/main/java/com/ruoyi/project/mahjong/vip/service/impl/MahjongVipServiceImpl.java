package com.ruoyi.project.mahjong.vip.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.mahjong.vip.domain.MahjongVipOrder;
import com.ruoyi.project.mahjong.vip.mapper.MahjongVipOrderMapper;
import com.ruoyi.project.mahjong.vip.service.IMahjongVipService;
import com.ruoyi.project.system.domain.SysUser;
import com.ruoyi.project.system.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 麻将会员服务实现
 */
@Service
public class MahjongVipServiceImpl implements IMahjongVipService {

    private static final Logger log = LoggerFactory.getLogger(MahjongVipServiceImpl.class);

    /** 订单号前缀，供 /pay/notify 路由识别 */
    public static final String ORDER_PREFIX = "MJ";

    /** 套餐定义：套餐编号 → {名称, 天数, 价格(元)}，与用户卡片 CARD_DATA 保持一致 */
    private static final Map<Integer, Object[]> PACKAGES = new LinkedHashMap<>();
    static {
        PACKAGES.put(1, new Object[]{"周财运加成卡",   7,   new BigDecimal("6.88")});
        PACKAGES.put(2, new Object[]{"半月财运加成卡", 15,  new BigDecimal("8.88")});
        PACKAGES.put(3, new Object[]{"月财运加成卡",   30,  new BigDecimal("18.88")});
        PACKAGES.put(4, new Object[]{"季财运加成卡",   90,  new BigDecimal("38.88")});
        PACKAGES.put(5, new Object[]{"半年财运加成卡", 180, new BigDecimal("58.88")});
    }

    @Autowired
    private MahjongVipOrderMapper vipOrderMapper;

    @Autowired
    private SysUserMapper userMapper;

    // ========================================================

    @Override
    public AjaxResult queryPackages() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<Integer, Object[]> e : PACKAGES.entrySet()) {
            Object[] v = e.getValue();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("packageKey", e.getKey());
            item.put("vipName", v[0]);
            item.put("vipDays", v[1]);
            item.put("payAmount", v[2]);
            list.add(item);
        }
        return AjaxResult.success(list);
    }

    @Override
    @Transactional
    public AjaxResult createOrder(Integer packageKey, Long userId) {
        log.info("麻将会员下单入参：packageKey={}, userId={}", packageKey, userId);

        if (packageKey == null || !PACKAGES.containsKey(packageKey)) {
            log.warn("麻将会员下单失败，套餐不存在：packageKey={}", packageKey);
            return AjaxResult.error("套餐不存在，可选值：1-周财运加成卡 2-半月财运加成卡 3-月财运加成卡 4-季财运加成卡 5-半年财运加成卡");
        }
        Object[] pkg = PACKAGES.get(packageKey);
        String vipName = (String) pkg[0];
        int vipDays = (int) pkg[1];
        BigDecimal payAmount = (BigDecimal) pkg[2];

        // userId 由 UnifiedOrderController 解析 token 后传入
        if (userId == null) {
            userId = SecurityUtils.getUserId();  // 独立调用时兜底
        }

        // 订单号：MJ + 时间戳 + 4 位随机
        String orderNo = ORDER_PREFIX + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + String.format("%04d", (int) (Math.random() * 10000));

        MahjongVipOrder order = new MahjongVipOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setVipDays(vipDays);
        order.setVipName(vipName);
        order.setPayAmount(payAmount);
        order.setPayStatus(MahjongVipOrder.STATUS_PENDING);
        order.setCreateTime(new Date());
        vipOrderMapper.insert(order);

        log.info("会员订单创建成功：userId={}, orderNo={}, vipName={}, vipDays={}, payAmount={}",
                userId, orderNo, vipName, vipDays, payAmount);

        AjaxResult result = AjaxResult.success("订单创建成功");
        result.put("orderNo", orderNo);
        result.put("packageKey", packageKey);
        result.put("vipName", vipName);
        result.put("vipDays", vipDays);
        result.put("payAmount", payAmount);
        return result;
    }

    @Override
    public AjaxResult queryMyVip() {
        Long userId = SecurityUtils.getUserId();
        SysUser user = userMapper.selectVipInfoById(userId);
        if (user == null) return AjaxResult.error("用户不存在");

        AjaxResult result = AjaxResult.success();
        result.put("memberVip", user.getMemberVip() == null ? 0 : user.getMemberVip());
        result.put("vipCreateTime", user.getVipCreateTime());
        result.put("vipExpireTime", user.getVipExpireTime());

        // 剩余天数
        long remainDays = 0L;
        if (Integer.valueOf(1).equals(user.getMemberVip()) && user.getVipExpireTime() != null) {
            LocalDate expire = user.getVipExpireTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate now = LocalDate.now();
            if (!expire.isBefore(now)) {
                remainDays = ChronoUnit.DAYS.between(now, expire);
            }
        }
        result.put("vipDayRemain", remainDays);
        return result;
    }

    @Override
    public MahjongVipOrder getOrderByUserIdAndId(Long userId, Long id) {
        if (userId == null || id == null) return null;
        return vipOrderMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MahjongVipOrder>()
                        .eq(MahjongVipOrder::getUserId, userId)
                        .eq(MahjongVipOrder::getId, id)
        );
    }

    @Override
    @Transactional
    public void handlePayNotify(String outTradeNo, String transactionId) throws Exception {
        log.info("会员支付回调：orderNo={}, transactionId={}", outTradeNo, transactionId);

        MahjongVipOrder order = vipOrderMapper.selectByOrderNo(outTradeNo);
        if (order == null) {
            throw new IllegalArgumentException("未找到订单：" + outTradeNo);
        }

        // 幂等门闩：必须是待支付才能开通，防止重复回调导致会员被多次续费
        boolean updated = vipOrderMapper.update(null,
                new LambdaUpdateWrapper<MahjongVipOrder>()
                        .eq(MahjongVipOrder::getOrderNo, outTradeNo)
                        .eq(MahjongVipOrder::getPayStatus, MahjongVipOrder.STATUS_PENDING)
                        .set(MahjongVipOrder::getPayStatus, MahjongVipOrder.STATUS_PAID)
                        .set(MahjongVipOrder::getTransactionId, transactionId)
                        .set(MahjongVipOrder::getPayTime, new Date())
        ) > 0;

        if (!updated) {
            log.warn("订单已处理，跳过：orderNo={}, status={}", outTradeNo, order.getPayStatus());
            return;
        }

        grantVip(order);
    }

    /**
     * 给用户开通 / 续期会员。
     * 续期规则：
     *   已是会员且未到期 → 从 vipExpireTime 顺延 vipDays
     *   非会员 / 已到期  → 从现在起算 vipDays，重置 vipCreateTime
     */
    private void grantVip(MahjongVipOrder order) {
        Long userId = order.getUserId();
        SysUser user = userMapper.selectVipInfoById(userId);
        if (user == null) {
            log.error("开通会员失败，用户不存在：userId={}", userId);
            throw new IllegalArgumentException("用户不存在");
        }

        int vipDays = order.getVipDays();
        Date now = new Date();
        Date expireTime;

        if (Integer.valueOf(1).equals(user.getMemberVip())
                && user.getVipExpireTime() != null
                && user.getVipExpireTime().after(now)) {
            // 未到期续期：在到期时间基础上顺延
            Calendar cal = Calendar.getInstance();
            cal.setTime(user.getVipExpireTime());
            cal.add(Calendar.DAY_OF_MONTH, vipDays);
            expireTime = cal.getTime();
        } else {
            // 新开通 / 已到期续费：从现在起算
            user.setVipCreateTime(now);
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, vipDays);
            expireTime = cal.getTime();
        }

        user.setMemberVip(1);
        user.setVipExpireTime(expireTime);
        user.setUpdateBy("wx");
        user.setUpdateTime(now);
        int rows = userMapper.updateVipInfo(user);
        if (rows != 1) {
            // 更新失败时抛异常回滚订单支付状态，等待微信重试回调
            throw new IllegalStateException("会员信息更新失败，userId=" + userId);
        }

        log.info("会员开通成功：userId={}, vipDays={}, 新到期={}", userId, vipDays, expireTime);
    }
}
