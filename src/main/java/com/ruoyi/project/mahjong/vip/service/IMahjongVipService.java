package com.ruoyi.project.mahjong.vip.service;

import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.mahjong.vip.domain.MahjongVipOrder;

/**
 * 麻将会员服务
 */
public interface IMahjongVipService {

    /** 获取可选购套餐列表（公开） */
    AjaxResult queryPackages();

    /**
     * 创建会员订单
     *
     * @param packageKey 套餐编号：1-周 2-半月 3-月 4-季 5-半年
     * @param userId     用户ID（外部传入，由 UnifiedOrderController 解析 token 后提供）
     */
    AjaxResult createOrder(Integer packageKey, Long userId);

    /** 查询当前用户会员状态（从 token 取 userId） */
    AjaxResult queryMyVip();

    /**
     * 按用户ID和订单ID查询会员订单详情
     */
    MahjongVipOrder getOrderByUserIdAndId(Long userId, Long id);

    /**
     * 支付回调处理（由 UnifiedPayController 调用）
     */
    void handlePayNotify(String outTradeNo, String transactionId) throws Exception;
}
