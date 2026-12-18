package com.ruoyi.project.mahjong.quiz.service;

import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizQuestion;
import com.ruoyi.project.mahjong.quiz.domain.vo.QuizQuestionVO;

import java.util.List;
import java.util.Map;

/** 麻将题目 Service 接口 */
public interface IMahjongQuizQuestionService {

    /** 查询题目列表（已补齐 imageUrl） */
    List<QuizQuestionVO> listWithTileImage(MahjongQuizQuestion query);

    /** 根据ID查询题目详情（已补齐 imageUrl） */
    QuizQuestionVO getByIdWithTileImage(Long id);

    /** 新增题目 */
    boolean save(MahjongQuizQuestion entity);

    /** 更新题目 */
    boolean updateById(MahjongQuizQuestion entity);

    /** 根据ID删除题目 */
    boolean removeById(Long id);

    /** 轻量查询：返回题目的 id + questionIndex + 当前用户的答题/收藏状态，按 questionIndex 升序；quizType 为空查全部 */
    List<Map<String, Object>> selectAllIdIndex(Integer quizType);

    /**
     * 答题：判题并落库答题记录（userId 从 token 获取）
     *
     * @param questionId         题目ID
     * @param userSelectedAnswer 用户选择的选项key
     * @return true-答对，false-答错
     */
    boolean submitAnswer(Long questionId, String userSelectedAnswer);

    /**
     * 收藏/取消收藏切换（userId 从 token 获取）
     *
     * @param questionId 题目ID
     * @return 切换后的收藏状态：true-已收藏，false-未收藏
     */
    boolean toggleFavorite(Long questionId);
}
