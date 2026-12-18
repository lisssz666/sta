--批量复制题目, 复制9组，每组210题，总共2100题。

INSERT INTO `game_statistics`.`mahjong_quiz_question`
(`question_index`, `title`, `difficulty`, `quiz_type`, `hand_tiles`, `options`,
 `correct_answer`, `analysis_text`, `analysis_tile_code`, `status`,
 `create_by`, `update_by`)
SELECT
  q.`question_index` + n.`i` * 210 AS `question_index`,
  q.`title`, q.`difficulty`, q.`quiz_type`, q.`hand_tiles`, q.`options`,
  q.`correct_answer`, q.`analysis_text`, q.`analysis_tile_code`, q.`status`,
  q.`create_by`, q.`update_by`
FROM (
  SELECT * FROM `game_statistics`.`mahjong_quiz_question`
  WHERE `quiz_type` = 1          -- 注意：反引号只包列名
  ORDER BY `id`
  LIMIT 210
) q
CROSS JOIN (
  SELECT 1 AS i UNION ALL SELECT 2 UNION ALL SELECT 3
  UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6
  UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
) n;

--(SELECT 1 AS i UNION ALL ... SELECT 9) n 就是手工造一张 1~9 的 9 行小表 n，CROSS JOIN 让它和 210 条原题做笛卡尔积，从而把每条原题复制 9 份，并用 n.i * 210 给每份的 question_index 做顺延偏移。
