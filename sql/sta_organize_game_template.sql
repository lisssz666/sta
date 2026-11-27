-- ----------------------------
-- 约赛模板表
-- 用于保存常用的约赛配置模板，方便用户快速发起约赛
-- ----------------------------
DROP TABLE IF EXISTS `sta_organize_game_template`;
CREATE TABLE `sta_organize_game_template` (
  `id`          bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `remark`      varchar(500) DEFAULT NULL COMMENT '备注',
  `status`      tinyint(4)   DEFAULT 0    COMMENT '状态（0-启用，1-禁用）',
  `pre_remark`  varchar(500) DEFAULT NULL COMMENT '前备注',
  `teams`      json         DEFAULT NULL COMMENT '球队数组（JSON格式存储）',
  `post_remark` varchar(500) DEFAULT NULL COMMENT '后备注',
  `user_id`     bigint(20)   DEFAULT NULL COMMENT '用户ID',
  `user_phone`  varchar(20)  DEFAULT NULL COMMENT '用户手机号',
  `user_qrcode` varchar(500) DEFAULT NULL COMMENT '用户二维码（联系方式图片URL，上传后同步到该用户所有模板）',
  `template_type` tinyint(4) DEFAULT 0 COMMENT '模板类型（0-自定义，1-球队约赛模板，2-球馆约赛模板）',
  `create_by`   varchar(64)  DEFAULT NULL COMMENT '创建者',
  `create_time` datetime     DEFAULT NULL COMMENT '创建时间',
  `update_by`   varchar(64)  DEFAULT NULL COMMENT '更新者',
  `update_time` datetime     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id`    (`user_id`),     -- 用户ID索引，加速按用户查询
  KEY `idx_user_phone` (`user_phone`)   -- 手机号索引，加速按手机号查询
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='约赛模板表';
