-- ===========================================
-- 用户表：用户名/昵称字符集改为 utf8mb4，支持 emoji（4字节字符）
-- 参照 sta_organize_game.pre_remark（utf8mb4 / utf8mb4_general_ci）
-- ===========================================

ALTER TABLE `sys_user`
  MODIFY COLUMN `user_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户账号',
  MODIFY COLUMN `nick_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户昵称';
  