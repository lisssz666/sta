package com.ruoyi.project.mahjong.quiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 麻将题目 Mapper */
@Mapper
public interface MahjongQuizQuestionMapper extends BaseMapper<MahjongQuizQuestion> {

    /** 查询题目列表（支持按 status 筛选，按 questionIndex 升序） */
    List<MahjongQuizQuestion> selectList(MahjongQuizQuestion entity);

    /** 获取当前最大的 question_index（新增题目时自动 +1 排序） */
    Integer selectMaxQuestionIndex();

    /** 判断手牌是否已存在（handTiles 为原牌序 JSON 数组串，如 ["1m","3m"]） */
    int countByHandTiles(String handTilesJson);

    /**
     * 根据 ID 更新（显式声明以覆盖 BaseMapper 默认实现，XML 中可指定 JacksonTypeHandler）
     * 注：BaseMapper.updateById 内置 SQL 走 TableField 反射，无法手动指定 TypeHandler
     */
    int updateById(@Param("entity") MahjongQuizQuestion entity);

    /** 轻量查询：返回所有题目的 id + questionIndex，并联查当前用户的答题/收藏状态，按 questionIndex 升序 */
    List<Map<String, Object>> selectAllIdIndex(@Param("userId") Long userId);

    /**
     * 统计答题进度：questionTotal-题目总数，questionProgress-该用户已答题目数
     */
    Map<String, Object> selectQuizProgress(@Param("userId") Long userId);
}
