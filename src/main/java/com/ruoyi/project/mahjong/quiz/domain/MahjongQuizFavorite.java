package com.ruoyi.project.mahjong.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 麻将题目收藏实体
 * (user_id, question_id) 唯一，重复收藏由唯一键兜底
 */
@Data
@TableName("mahjong_quiz_favorite")
public class MahjongQuizFavorite {

    /** 主键ID */
    private Long id;

    /** 用户ID（后端从 token 获取） */
    private Long userId;

    /** 题目ID */
    private Long questionId;

    /** 收藏时间 */
    private Date createTime;
}
