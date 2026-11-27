package com.ruoyi.project.mahjong.quiz.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 麻将题目完整返回视图
 * 与前端约定的数据结构对齐
 *
 * 解析字段扁平化：correctTileCode 直接返回图片 URL，不再包 analysis 层
 */
@Data
public class QuizQuestionVO {

    /** 题目ID */
    private Long id;

    /** 题目序号（展示用） */
    private Integer questionIndex;

    /** 题目标题 */
    private String title;

    /** 题目难度（返回数字） */
    private Integer difficulty;

    /** 题目类型：1-红中拆搭，2-全国通用拆搭 */
    private Integer quizType;

    /** 手牌列表（已补齐 imageUrl） */
    private List<TileVO> handTiles;

    /** 选项列表（已补齐 tile.imageUrl） */
    private List<OptionVO> options;

    /** 正确答案（选项key，如 A） */
    private String correctAnswer;

    /** 用户选择的答案（答题时传入，非持久化字段） */
    private String userSelectedAnswer;

    /** 判题结果：true-答对，false-答错（仅答题接口返回，非持久化字段） */
    private Boolean isCorrect;

    /** 正确答案对应牌的 code（如 3m） */
    private String analysisTileCode;

    /** 正确答案对应牌的图片 URL（直接返回，前端无需再查字典） */
    private String analysisTileImageUrl;

    /** 解析文字 */
    private String analysisText;

    /** 当前用户是否已收藏：1-是，0-否（未登录也返回 0） */
    private Integer isFavorite;
}
