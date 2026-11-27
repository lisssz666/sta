package com.ruoyi.project.mahjong.quiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 麻将题目收藏 Mapper
 * CRUD 均走 XML，避免全局逻辑删除配置影响（表无 deleted 字段）
 */
@Mapper
public interface MahjongQuizFavoriteMapper extends BaseMapper<MahjongQuizFavorite> {

    /** 新增收藏 */
    int insert(MahjongQuizFavorite entity);

    /** 取消收藏（物理删除） */
    int deleteByUserAndQuestion(@Param("userId") Long userId, @Param("questionId") Long questionId);

    /** 是否已收藏：>0 表示已收藏 */
    int countByUserAndQuestion(@Param("userId") Long userId, @Param("questionId") Long questionId);

    /** 批量查询某用户在指定题目集合中已收藏的 questionId 列表 */
    java.util.List<Long> selectFavoriteQuestionIds(@Param("userId") Long userId,
                                                    @Param("questionIds") java.util.List<Long> questionIds);
}
