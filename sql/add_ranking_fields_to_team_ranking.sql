-- ===========================================
-- 球队榜表新增字段
-- ===========================================

-- 球队ID
ALTER TABLE `sta_team_ranking` ADD COLUMN `team_id` BIGINT(20) DEFAULT NULL COMMENT '球队ID' AFTER `games_played`;

-- 胜/负（胜率）
ALTER TABLE `sta_team_ranking` ADD COLUMN `winloss` DOUBLE DEFAULT 0 COMMENT '胜/负' AFTER `team_id`;

-- 净胜分
ALTER TABLE `sta_team_ranking` ADD COLUMN `goal` INT(11) DEFAULT 0 COMMENT '净胜分' AFTER `winloss`;

-- 积分
ALTER TABLE `sta_team_ranking` ADD COLUMN `integral` INT(11) DEFAULT 0 COMMENT '积分' AFTER `goal`;

-- 排名
ALTER TABLE `sta_team_ranking` ADD COLUMN `ranking` INT(11) DEFAULT 0 COMMENT '排名' AFTER `integral`;

-- 为球队ID添加索引
CREATE INDEX `idx_sta_team_ranking_team_id` ON `sta_team_ranking`(`team_id`);
