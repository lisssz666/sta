-- ================================================================
-- 微信账号数据隔离 - 表结构变更脚本
-- 功能：为约赛/场地/球队/球员表增加 user_id、user_phone 字段，
--       实现每个账号独立管理自己的数据（约赛模板表已含该字段无需修改）
-- 执行前请先备份相关表数据
-- ================================================================

-- 1. 约赛表：增加发布用户字段
ALTER TABLE `sta_organize_game`
    ADD COLUMN `user_id`    bigint(20)  DEFAULT NULL COMMENT '发布用户ID（账号数据隔离）' AFTER `is_hide`,
    ADD COLUMN `user_phone` varchar(20) DEFAULT NULL COMMENT '发布用户手机号' AFTER `user_id`;

-- 2. 场地表：增加创建用户字段
ALTER TABLE `sta_game_address`
    ADD COLUMN `user_id`    bigint(20)  DEFAULT NULL COMMENT '创建用户ID（账号数据隔离）' AFTER `created_at`,
    ADD COLUMN `user_phone` varchar(20) DEFAULT NULL COMMENT '创建用户手机号' AFTER `user_id`;

-- 3. 球队表：增加创建用户字段
ALTER TABLE `sta_team`
    ADD COLUMN `user_id`    bigint(20)  DEFAULT NULL COMMENT '创建用户ID（账号数据隔离）' AFTER `coach_phone`,
    ADD COLUMN `user_phone` varchar(20) DEFAULT NULL COMMENT '创建用户手机号' AFTER `user_id`;

-- 4. 球员表：增加创建用户字段（球员归属跟随其所属球队的创建人）
ALTER TABLE `sta_player`
    ADD COLUMN `user_id`    bigint(20)  DEFAULT NULL COMMENT '创建用户ID（账号数据隔离）' AFTER `team_id`,
    ADD COLUMN `user_phone` varchar(20) DEFAULT NULL COMMENT '创建用户手机号' AFTER `user_id`;

-- ================================================================
-- 索引：加速按用户维度查询（列表页都按 user_id 过滤）
-- ================================================================
ALTER TABLE `sta_organize_game` ADD INDEX `idx_user_id` (`user_id`);
ALTER TABLE `sta_game_address`  ADD INDEX `idx_user_id` (`user_id`);
ALTER TABLE `sta_team`          ADD INDEX `idx_user_id` (`user_id`);
ALTER TABLE `sta_player`        ADD INDEX `idx_user_id` (`user_id`);

-- ================================================================
-- 存量数据回填（可选）：将历史数据归属到某个默认账号
-- 使用方法：将 @default_user_id 替换为实际用户ID后执行
-- ================================================================
-- SET @default_user_id = 1;  -- 默认归属的用户ID
-- SET @default_user_phone = '13800000000';  -- 默认归属的用户手机号
--
-- UPDATE sta_organize_game SET user_id = @default_user_id, user_phone = @default_user_phone WHERE user_id IS NULL;
-- UPDATE sta_game_address  SET user_id = @default_user_id, user_phone = @default_user_phone WHERE user_id IS NULL;
-- UPDATE sta_team          SET user_id = @default_user_id, user_phone = @default_user_phone WHERE user_id IS NULL;
-- -- 球员跟随所属球队的创建人归属
-- UPDATE sta_player p INNER JOIN sta_team t ON p.team_id = t.id
--     SET p.user_id = t.user_id, p.user_phone = t.user_phone WHERE p.user_id IS NULL;
