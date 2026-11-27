package com.ruoyi.project.mahjong.quiz.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import javax.persistence.*;
import java.util.List;
import java.util.Map;

/**
 * 麻将题目实体
 * handTiles / optionList 只存 tile code（与 tile_dict 关联解析 imageUrl）
 */
@Data
@Table(name = "mahjong_quiz_question")
@TableName("mahjong_quiz_question")
public class MahjongQuizQuestion extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 题目序号（展示用） */
    @Column(name = "question_index")
    private Integer questionIndex;

    /** 题目标题 */
    @Column(name = "title", length = 200, nullable = false)
    private String title;

    /** 手牌（JSON数组，只存 tile code） */
    @Column(name = "hand_tiles", columnDefinition = "JSON")
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> handTiles;

    /** 选项（JSON数组，每项含 key 和 tileCode）；Java 属性名 optionList，数据库列名仍为 options */
    @Column(name = "options", columnDefinition = "JSON")
    @TableField(value = "options", typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> optionList;

    /** 正确答案（选项key，如 A/B/C/D） */
    @Column(name = "correct_answer", length = 5, nullable = false)
    private String correctAnswer;

    /** 解析文字 */
    @Column(name = "analysis_text", length = 1000)
    private String analysisText;

    /** 解析涉及的关键牌 code */
    @Column(name = "analysis_tile_code", length = 10)
    private String analysisTileCode;

    /** 题目难度：1-初级，2-中级，3-高级 */
    @Column(name = "difficulty")
    private Integer difficulty;

    /** 题目类型：1-红中拆搭，2-全国通用拆搭 */
    @Column(name = "quiz_type")
    private Integer quizType;

    /** 状态（0-启用，1-禁用） */
    @Column(name = "status")
    private Integer status;
}
