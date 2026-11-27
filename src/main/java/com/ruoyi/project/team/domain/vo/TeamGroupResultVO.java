package com.ruoyi.project.team.domain.vo;

import lombok.Data;
import java.util.List;

/**
 * 球队分组结果VO（接口最外层data）
 * 
 * 包含所有分组列表及汇总统计信息
 */
@Data
public class TeamGroupResultVO {
    /** 分组列表 */
    private List<TeamGroupVO> groups;

    /** 分组总数 */
    private Integer totalGroups;

    /** 球队总数 */
    private Integer totalTeams;
}
