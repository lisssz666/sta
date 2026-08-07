package com.ruoyi.project.group.service;

import com.ruoyi.project.group.domain.StaTeamGroup;
import com.ruoyi.project.group.domain.dto.AddTeamsRequest;
import com.ruoyi.project.group.domain.vo.GroupTableDTO;

import java.util.List;

/**
 * 球队分组服务接口
 */
public interface StaTeamGroupService {

    /**
     * 新建球队分组
     */
    int insertTeamGroup(StaTeamGroup teamGroup);

    /**
     * 编辑球队分组
     */
    int updateTeamGroup(StaTeamGroup teamGroup);

    /**
     * 删除球队分组
     */
    int deleteTeamGroup(Long id);

    /**
     * 根据联赛ID查询分组表格数据
     * 返回包含表头和行数据的表格结构，用于前端展示积分榜
     * 
     * @param leagueId 联赛ID
     * @return 分组表格数据列表
     */
    List<GroupTableDTO> selectGroupTableByLeagueId(Long leagueId);

    /**
     * 批量向分组中添加球队ID
     * @return 操作结果
     */
    int addTeamsToGroup(AddTeamsRequest request);

    /**
     * 批量从分组中删除球队ID
     * @return 操作结果
     */
    int removeTeamsFromGroup(AddTeamsRequest request);
}

