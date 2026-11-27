package com.ruoyi.project.mahjong.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 麻将答题记录实体
 * 每次答题插入一条，同一题的最新一条代表当前答题状态
 */
@Data
@TableName("mahjong_quiz_attempt")
public class MahjongQuizAttempt {

    /** 主键ID */
    private Long id;

    /** 用户ID（后端从 token 获取） */
    private Long userId;

    /** 题目ID */
    private Long questionId;

    /** 用户选择的选项key（如 A/B/C/D） */
    private String userAnswer;

    /** 是否正确：1-对，0-错 */
    private Integer isCorrect;

    /** 答题时间 */
    private Date answerTime;
}
