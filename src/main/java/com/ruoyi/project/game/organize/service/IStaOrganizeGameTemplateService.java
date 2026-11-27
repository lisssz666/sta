package com.ruoyi.project.game.organize.service;

import com.ruoyi.project.game.organize.domain.StaOrganizeGameTemplateEntity;

import java.util.List;
import java.util.Map;

/**
 * 约赛模板Service接口
 */
public interface IStaOrganizeGameTemplateService {

    /** 补齐该用户的两个固定通用模板（1-球队约赛模板，2-球馆约赛模板） */
    void initDefaultTemplates(Long userId);

    /** 查询约赛模板列表 */
    List<StaOrganizeGameTemplateEntity> list(StaOrganizeGameTemplateEntity entity);

    /** 根据ID查询约赛模板 */
    StaOrganizeGameTemplateEntity getById(Long id);

    /** 新增约赛模板 */
    boolean save(Map<String, Object> requestData);

    /** 更新约赛模板 */
    boolean updateById(Map<String, Object> requestData);

    /** 根据ID删除约赛模板 */
    boolean removeById(Long id);
}
