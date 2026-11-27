-- ================================================================
-- 约赛模板：新增模板类型字段
-- 0-自定义模板，1-球队约赛模板，2-球馆约赛模板
-- 每个用户首次查询模板列表时，服务端会自动补齐两个固定通用模板（1、2）
-- ================================================================

ALTER TABLE `sta_organize_game_template`
    ADD COLUMN `template_type` tinyint(4) DEFAULT 0
    COMMENT '模板类型（0-自定义，1-球队约赛模板，2-球馆约赛模板）'
    AFTER `user_qrcode`;

-- 存量模板统一标记为自定义
UPDATE `sta_organize_game_template` SET `template_type` = 0 WHERE `template_type` IS NULL;
