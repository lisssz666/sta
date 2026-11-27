-- ================================================================
-- 麻将题库管理 - 建表脚本
-- 模块：mahjong.quiz （与现有业务完全独立）
-- ================================================================

-- ----------------------------------------------------------------
-- 1. 麻将牌字典表：存储 code ↔ imageUrl 固定映射
--    所有题库引用瓦片时只存 code，查询时自动关联解析 imageUrl
-- ----------------------------------------------------------------
DROP TABLE IF EXISTS `mahjong_tile_dict`;
CREATE TABLE `mahjong_tile_dict` (
  `id`         bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `code`       varchar(10)  NOT NULL                 COMMENT '牌编码（如 1m/9m/1p/东/中）',
  `name`       varchar(20)  DEFAULT NULL             COMMENT '牌中文名（如 一万/红中）',
  `image_url`  varchar(500) NOT NULL                 COMMENT '牌面图片完整URL',  
  `sort`       int(11)      DEFAULT 0                COMMENT '排序号',
  `create_by`  varchar(64)  DEFAULT NULL             COMMENT '创建者',
  `create_time` datetime     DEFAULT NULL             COMMENT '创建时间',
  `update_by`  varchar(64)  DEFAULT NULL             COMMENT '更新者',
  `update_time` datetime     DEFAULT NULL             COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)   -- code 唯一，保证一张牌只有一条映射
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='麻将牌字典表（code↔imageUrl 固定映射）';


-- ----------------------------------------------------------------
-- 2. 麻将题目表：存储题库题目
--    hand_tiles / options / analysis 用 JSON 存储，只存 code
--    查询时通过 tile_dict 自动补齐 imageUrl
-- ----------------------------------------------------------------
DROP TABLE IF EXISTS `mahjong_quiz_question`;
CREATE TABLE `mahjong_quiz_question` (
  `id`               bigint(20)   NOT NULL AUTO_INCREMENT COMMENT '题目ID（主键）',
  `question_index`   int(11)      DEFAULT 0                COMMENT '题目序号（展示用）',
  `title`            varchar(200) NOT NULL                 COMMENT '题目标题（如：这手牌应该打哪张？）',
  `difficulty`       tinyint(4)   DEFAULT 1                COMMENT '题目难度（1-初级，2-中级，3-高级）',
  `quiz_type`        tinyint(4)   DEFAULT 1                COMMENT '题目类型（1-红中拆搭，2-全国通用拆搭）',
  `hand_tiles`       json         NOT NULL                 COMMENT '手牌（JSON数组，只存 tile code）',
  `options`          json         NOT NULL                 COMMENT '选项（JSON数组，含 key 和 tile code）',
  `correct_answer`   varchar(5)   NOT NULL                 COMMENT '正确答案（选项key，如 A/B/C/D）',
  `analysis_text`    varchar(1000) DEFAULT NULL            COMMENT '解析文字',
  `analysis_tile_code` varchar(10) DEFAULT NULL             COMMENT '解析涉及的关键牌 code（可选）',
  `status`           tinyint(4)   DEFAULT 0                COMMENT '状态（0-启用，1-禁用）',
  `create_by`        varchar(64)  DEFAULT NULL             COMMENT '创建者',
  `create_time`      datetime     DEFAULT NULL             COMMENT '创建时间',
  `update_by`        varchar(64)  DEFAULT NULL             COMMENT '更新者',
  `update_time`      datetime     DEFAULT NULL             COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_difficulty` (`difficulty`),
  KEY `idx_quiz_type` (`quiz_type`),
  KEY `idx_question_index` (`question_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='麻将题目表';


-- ----------------------------------------------------------------
-- 初始化麻将牌字典（示例数据，可按需增删）
-- code 规则：1-9m(万) / 1-9p(饼) / 1-9s(条) / 东/南/西/北(风) / 中/发/白(箭)
-- ----------------------------------------------------------------
INSERT INTO `mahjong_tile_dict` (`code`, `name`, `image_url`, `sort`) VALUES
('1m', '一万', 'https://cdn.example.com/tiles/1m.png', 1),
('2m', '二万', 'https://cdn.example.com/tiles/2m.png', 2),
('3m', '三万', 'https://cdn.example.com/tiles/3m.png', 3),
('4m', '四万', 'https://cdn.example.com/tiles/4m.png', 4),
('5m', '五万', 'https://cdn.example.com/tiles/5m.png', 5),
('6m', '六万', 'https://cdn.example.com/tiles/6m.png', 6),
('7m', '七万', 'https://cdn.example.com/tiles/7m.png', 7),
('8m', '八万', 'https://cdn.example.com/tiles/8m.png', 8),
('9m', '九万', 'https://cdn.example.com/tiles/9m.png', 9),
('1p', '一饼', 'https://cdn.example.com/tiles/1p.png', 10),
('2p', '二饼', 'https://cdn.example.com/tiles/2p.png', 11),
('3p', '三饼', 'https://cdn.example.com/tiles/3p.png', 12),
('4p', '四饼', 'https://cdn.example.com/tiles/4p.png', 13),
('5p', '五饼', 'https://cdn.example.com/tiles/5p.png', 14),
('6p', '六饼', 'https://cdn.example.com/tiles/6p.png', 15),
('7p', '七饼', 'https://cdn.example.com/tiles/7p.png', 16),
('8p', '八饼', 'https://cdn.example.com/tiles/8p.png', 17),
('9p', '九饼', 'https://cdn.example.com/tiles/9p.png', 18),
('1s', '一条', 'https://cdn.example.com/tiles/1s.png', 19),
('2s', '二条', 'https://cdn.example.com/tiles/2s.png', 20),
('3s', '三条', 'https://cdn.example.com/tiles/3s.png', 21),
('4s', '四条', 'https://cdn.example.com/tiles/4s.png', 22),
('5s', '五条', 'https://cdn.example.com/tiles/5s.png', 23),
('6s', '六条', 'https://cdn.example.com/tiles/6s.png', 24),
('7s', '七条', 'https://cdn.example.com/tiles/7s.png', 25),
('8s', '八条', 'https://cdn.example.com/tiles/8s.png', 26),
('9s', '九条', 'https://cdn.example.com/tiles/9s.png', 27),
('E',  '东风', 'https://cdn.example.com/tiles/E.png', 28),
('S',  '南风', 'https://cdn.example.com/tiles/S.png', 29),
('W',  '西风', 'https://cdn.example.com/tiles/W.png', 30),
('N',  '北风', 'https://cdn.example.com/tiles/N.png', 31),
('Z',  '红中', 'https://cdn.example.com/tiles/Z.png', 32),
('F',  '发财', 'https://cdn.example.com/tiles/F.png', 33),
('B',  '白板', 'https://cdn.example.com/tiles/B.png', 34);


-- ----------------------------------------------------------------
-- 初始化示例题目
-- ----------------------------------------------------------------
INSERT INTO `mahjong_quiz_question`
  (`question_index`, `title`, `hand_tiles`, `options`, `correct_answer`, `analysis_text`, `analysis_tile_code`)
VALUES
  (1,
   '这手牌，应该打哪张？',
   '["1m","1m","1m","2s","3s","4s","5s","6s","2p","3p","4p","5p","6p","7p"]',
   '[{"key":"A","tileCode":"3m"},{"key":"B","tileCode":"2s"},{"key":"C","tileCode":"3p"},{"key":"D","tileCode":"6m"}]',
   'A',
   '这手牌是缺将的牌，只有选择打三万或者二条...',
   '3m');


-- ----------------------------------------------------------------
-- 3. 答题记录表：记录用户每次答题情况（同一题可多次作答，取最新一条作为当前状态）
-- ----------------------------------------------------------------
DROP TABLE IF EXISTS `mahjong_quiz_attempt`;
CREATE TABLE `mahjong_quiz_attempt` (
  `id`          bigint(20)  NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id`     bigint(20)  NOT NULL                COMMENT '用户ID',
  `question_id` bigint(20)  NOT NULL                COMMENT '题目ID',
  `user_answer` varchar(5)  NOT NULL                COMMENT '用户选择的选项key（如 A/B/C/D）',
  `is_correct`  tinyint(4)  NOT NULL                COMMENT '是否正确：1-对，0-错',
  `answer_time` datetime    DEFAULT NULL            COMMENT '答题时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_question` (`user_id`, `question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='麻将答题记录表';


-- ----------------------------------------------------------------
-- 4. 题目收藏表：一个用户对同一题只收藏一次（唯一键约束）
-- ----------------------------------------------------------------
DROP TABLE IF EXISTS `mahjong_quiz_favorite`;
CREATE TABLE `mahjong_quiz_favorite` (
  `id`          bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id`     bigint(20) NOT NULL                COMMENT '用户ID',
  `question_id` bigint(20) NOT NULL                COMMENT '题目ID',
  `create_time` datetime   DEFAULT NULL            COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_question` (`user_id`, `question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='麻将题目收藏表';
