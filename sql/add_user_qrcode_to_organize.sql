-- 为约赛和约赛模板添加用户二维码字段（联系方式图片URL）
-- 约赛模板上传一次二维码即自动同步到该用户所有模板，约赛发布时自动从模板填充

-- 1. 约赛表
ALTER TABLE `sta_organize_game`
    ADD COLUMN `user_qrcode` varchar(500) DEFAULT NULL COMMENT '用户二维码（联系方式图片URL）'
    AFTER `user_phone`;

-- 2. 约赛模板表
ALTER TABLE `sta_organize_game_template`
    ADD COLUMN `user_qrcode` varchar(500) DEFAULT NULL COMMENT '用户二维码（联系方式图片URL，上传后自动同步到该用户所有模板和约赛）'
    AFTER `user_phone`;
