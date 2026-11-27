package com.ruoyi.project.game.organize.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.game.organize.domain.StaOrganizeGameTemplateEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 约赛模板Mapper接口
 */
@Mapper
public interface StaOrganizeGameTemplateMapper extends BaseMapper<StaOrganizeGameTemplateEntity> {

    /** 查询约赛模板列表 */
    List<StaOrganizeGameTemplateEntity> selectAllList(StaOrganizeGameTemplateEntity entity);

    /** 插入约赛模板 */
    int insert(StaOrganizeGameTemplateEntity entity);

    /** 根据ID删除约赛模板 */
    int deleteById(Long id);

    /** 根据ID查询约赛模板 */
    StaOrganizeGameTemplateEntity selectById(Long id);

    /** 根据ID更新约赛模板 */
    int updateById(@Param("entity") StaOrganizeGameTemplateEntity entity);

    /** 按用户ID批量更新二维码（上传一次同步到该用户所有模板） */
    int updateQrcodeByUserId(@Param("userId") Long userId, @Param("userQrcode") String userQrcode);

    /** 查询某用户最新模板的二维码（发布约赛时自动填充） */
    String selectLatestQrcodeByUserId(Long userId);

    /** 查询某用户已存在的默认模板类型（1-球队，2-球馆），用于补齐默认模板 */
    List<Integer> selectDefaultTypesByUserId(Long userId);
}
