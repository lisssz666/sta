-- ===========================================
-- 用户表：会员标识 member_vip 改为数字类型
-- ===========================================

-- 由 VARCHAR('0'/'1') 改为 TINYINT（0-非会员，1-会员），已有数据自动转换
ALTER TABLE `sys_user` MODIFY COLUMN `member_vip` TINYINT DEFAULT 0 COMMENT '是否会员，1是，0否';
