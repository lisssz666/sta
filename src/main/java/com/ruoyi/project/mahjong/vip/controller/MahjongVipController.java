package com.ruoyi.project.mahjong.vip.controller;

import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.mahjong.vip.service.IMahjongVipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 麻将会员中心 Controller
 *
 * 完整链路：
 *   GET  /mahjong/vip/packages       看套餐（公开）
 *   POST /mahjong/vip/createOrder    选套餐生成 MJ 订单（需登录）
 *   POST /pay/unified                payType=MAHJONG 统一下单（无需登录，前端带 code）
 *   POST /pay/notify                 微信回调解密后自动路由 handlePayNotify
 *   GET  /mahjong/vip/myVip          查自己会员状态（需登录）
 */
@RestController
@RequestMapping("/mahjong/vip")
public class MahjongVipController {

    @Autowired
    private IMahjongVipService mahjongVipService;

    /** 获取可选购套餐列表 */
    @GetMapping("/packages")
    public AjaxResult packages() {
        return mahjongVipService.queryPackages();
    }

    /** 创建会员订单（也可走统一入口 POST /unified-order/create?orderType=VIP） */
    @PostMapping("/createOrder")
    public AjaxResult createOrder(@RequestBody Map<String, Object> body) {
        // 套餐编号：1-周 2-半月 3-月 4-季 5-半年
        Object raw = body == null ? null : body.get("packageKey");
        Integer packageKey;
        try {
            packageKey = raw == null ? null : Integer.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            return AjaxResult.error("套餐编号必须为数字：1-周 2-半月 3-月 4-季 5-半年");
        }
        return mahjongVipService.createOrder(packageKey, SecurityUtils.getUserId());
    }

    /** 查询当前用户会员状态 */
    @GetMapping("/myVip")
    public AjaxResult myVip() {
        return mahjongVipService.queryMyVip();
    }
}
