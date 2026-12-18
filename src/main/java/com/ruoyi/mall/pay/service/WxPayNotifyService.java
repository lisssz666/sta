package com.ruoyi.mall.pay.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.mall.order.domain.MallOrder;
import com.ruoyi.mall.order.service.impl.MallOrderServiceImpl;
import com.ruoyi.mall.pay.service.utils.WXPayUtility;
import com.ruoyi.project.mahjong.vip.service.IMahjongVipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.util.Map;

/*
 * 验签 + 解密 + 业务处理类
 * */
@Slf4j
@Service
@RequiredArgsConstructor
public class  WxPayNotifyService {

    private final ObjectMapper mapper = new ObjectMapper();
    @Value("${wechat.pay.APIv3_key}")
    private String APIv3Key;

    // 商户配置  ： 商户号、证书序列号、私钥、公钥
    @Value("${wechat.cert.pub_wechatpay}")
    private String pub_wechatpay;
    @Value("${wechat.cert.pub_key}")
    private String pub_key;
    @Value("${wechat.cert.apiclient_key}")
    private String apiclient_key;

    private final MallOrderServiceImpl mallOrderServiceImpl;
    /** 麻将会员服务 */
    private final IMahjongVipService mahjongVipService;

    public String handle(String body, Map<String, String> headers) {
        try {
            // 1. 验签
            if (!verifySignature(body, headers)) {
                log.warn("验签失败");
                return "fail";
            }
            // 2. 解密
            Map<String, Object> map = mapper.readValue(body, Map.class);
            Map<String, Object> resource = (Map<String, Object>) map.get("resource");
            String ciphertext   = (String) resource.get("ciphertext");
            String associated   = (String) resource.get("associated_data");
            String nonce        = (String) resource.get("nonce");

            String plainJson = WXPayUtility.decrypt(ciphertext, associated, nonce, APIv3Key);
            log.info("解密后：{}", plainJson);

            // 3. 业务处理（幂等）
            return processBusiness(plainJson);
        } catch (Exception e) {
            log.error("回调处理异常", e);
            return "fail";
        }
    }

    /* ---------- 私有辅助方法 ---------- */
    private boolean verifySignature(String body, Map<String, String> headers) throws Exception {
        String serial    = headers.get("wechatpay-serial");
        String signature = headers.get("wechatpay-signature");
        String timestamp = headers.get("wechatpay-timestamp");
        String nonce     = headers.get("wechatpay-nonce");
        log.warn("timestamp：{}", timestamp);
        String signStr = timestamp + "\n" + nonce + "\n" + body + "\n";
        log.warn("signStr：{}", signStr);
        // 公钥模式（PUB_KEY_ID_ 开头）用 pub_key.pem，平台证书模式用 wechatpay.pem
        boolean pubKeyMode = serial != null && serial.startsWith("PUB_KEY_ID_");
        String certPath = pubKeyMode ? pub_key : pub_wechatpay;
        log.warn("验签模式：{}, 证书路径：{}", pubKeyMode ? "公钥模式" : "平台证书模式", certPath);

        try {
            PublicKey key = pubKeyMode ?
                    WXPayUtility.loadPublicKeyFromPath(certPath) :
                    WXPayUtility.loadPublicWechatpayPath(certPath);
            return WXPayUtility.verify(signature, signStr, key);
        } catch (Exception e) {
            // 诊断：确认文件是否存在、当前进程能否读取、工作目录，便于排查容器未挂载/软链断链
            java.io.File f = new java.io.File(certPath);
            log.error("证书加载失败：path={}, exists={}, canRead={}, user.dir={}",
                    certPath, f.exists(), f.canRead(), System.getProperty("user.dir"), e);
            throw e;
        }
    }

    private String processBusiness(String plainJson) throws Exception {
        Map<String, Object> map = mapper.readValue(plainJson, Map.class);
        String outTradeNo = (String) map.get("out_trade_no");
        String tradeState = (String) map.get("trade_state");
        String transactionId = (String) map.get("transaction_id");
        log.warn("回调map：{}", map);

        if (!"SUCCESS".equals(tradeState)) {
            log.warn("非成功回调：{}", tradeState);
            return "success";
        }

        // MJ 前缀：麻将会员订单
        if (outTradeNo != null && outTradeNo.startsWith("MJ")) {
            log.info("麻将会员回调：orderNo={}, transactionId={}", outTradeNo, transactionId);
            try {
                mahjongVipService.handlePayNotify(outTradeNo, transactionId);
                return "success";
            } catch (Exception e) {
                log.error("麻将会员回调处理失败", e);
                throw e;  // 抛异常让微信重试
            }
        }

        // 原有：商城订单
        MallOrder order = mallOrderServiceImpl.lambdaQuery()
                .eq(MallOrder::getOrderNo, outTradeNo)
                .eq(MallOrder::getDeleted, 0)
                .one();
        if (order == null) return "fail";
        if ("1".equals(order.getStatus())) return "success";

        order.setStatus(1);
        order.setTransactionId(transactionId);
        order.setPayTime(LocalDateTime.now());
        log.warn("更新商城订单order：{}", order);
        mallOrderServiceImpl.updateById(order);

        return "success";
    }
}
