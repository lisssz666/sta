-- ============================================================
-- 麻将会员支付 — 数据库变更
-- 1) 新建会员订单表（MJ 前缀）
-- 2) sys_user 追加 vip_expire_time（支持未到期续期顺延）
-- ============================================================

-- 1. 会员订单表
CREATE TABLE IF NOT EXISTS `mahjong_vip_order` (
  `id`             bigint(20)    NOT NULL AUTO_INCREMENT,
  `order_no`       varchar(64)   NOT NULL                 COMMENT '商户订单号，MJ 前缀，全局唯一',
  `user_id`        bigint(20)    NOT NULL                 COMMENT '下单用户ID',
  `vip_days`       int(11)       NOT NULL                 COMMENT '会员天数：7 / 30 / 90',
  `vip_name`       varchar(32)   NOT NULL                 COMMENT '套餐名：周卡 / 月卡 / 季卡',
  `pay_amount`     decimal(10,2) NOT NULL                 COMMENT '实际支付金额（元）',
  `pay_status`     tinyint(4)    NOT NULL DEFAULT 0       COMMENT '支付状态：0-待支付 1-已支付 2-已退款',
  `transaction_id` varchar(64)   DEFAULT NULL             COMMENT '微信支付单号（回调写入）',
  `openid`         varchar(64)   DEFAULT NULL             COMMENT '微信 openid（回调写入）',
  `pay_time`       datetime      DEFAULT NULL             COMMENT '微信支付时间',
  `create_time`    datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`    datetime      NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_pay_status` (`pay_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='麻将会员订单';

-- 2. sys_user 追加 vip_expire_time（如已存在请跳过）
-- ALTER TABLE sys_user
--   ADD COLUMN `vip_expire_time` datetime DEFAULT NULL
--   COMMENT '会员到期时间（支持未到期续期顺延）'
--   AFTER `vip_create_time`;
