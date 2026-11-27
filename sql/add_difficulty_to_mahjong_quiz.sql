-- ================================================================
-- 麻将题目表：新增题目难度分类字段
-- 取值：1-初级，2-中级，3-高级（入参数字，返回文字）
-- 适用于已建表的数据库（全新库直接用 mahjong_quiz.sql 即可）
-- ================================================================

ALTER TABLE `mahjong_quiz_question`
    ADD COLUMN `difficulty` tinyint(4) DEFAULT 1 COMMENT '题目难度（1-初级，2-中级，3-高级）' AFTER `title`,
    ADD KEY `idx_difficulty` (`difficulty`);

-- 存量题目统一归为初级（按需调整）
UPDATE `mahjong_quiz_question` SET `difficulty` = 1 WHERE `difficulty` IS NULL;

-- 若此前已按 varchar('初级'/'中级'/'高级') 建过该字段，执行下面两句转换：
-- ALTER TABLE `mahjong_quiz_question` MODIFY COLUMN `difficulty` tinyint(4) DEFAULT 1 COMMENT '题目难度（1-初级，2-中级，3-高级）';
-- UPDATE `mahjong_quiz_question` SET `difficulty` = CASE `difficulty` WHEN '中级' THEN 2 WHEN '高级' THEN 3 ELSE 1 END;
