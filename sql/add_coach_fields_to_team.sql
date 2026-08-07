-- ===========================================
-- 球队表新增字段：教练姓名和教练电话
-- ===========================================

-- 教练姓名
ALTER TABLE `sta_team` ADD COLUMN `coach_name` VARCHAR(100) DEFAULT NULL COMMENT '教练姓名' AFTER `league_id`;

-- 教练联系电话
ALTER TABLE `sta_team` ADD COLUMN `coach_phone` VARCHAR(20) DEFAULT NULL COMMENT '教练联系电话' AFTER `coach_name`;
