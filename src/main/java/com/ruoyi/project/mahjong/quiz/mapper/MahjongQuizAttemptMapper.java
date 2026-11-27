package com.ruoyi.project.mahjong.quiz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizAttempt;
import org.apache.ibatis.annotations.Mapper;

/**
 * 麻将答题记录 Mapper
 * 显式声明 insert 走 XML，避免全局逻辑删除配置影响（表无 deleted 字段）
 */
@Mapper
public interface MahjongQuizAttemptMapper extends BaseMapper<MahjongQuizAttempt> {

    /** 新增一条答题记录 */
    int insert(MahjongQuizAttempt entity);
}
