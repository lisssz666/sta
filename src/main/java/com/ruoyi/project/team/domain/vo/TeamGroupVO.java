package com.ruoyi.project.team.domain.vo;

import lombok.Data;
import java.util.List;

/**
 * 球队分组VO（按组别分类的球队列表）
 * 
 * 用于 /team/groupList 接口返回，每个分组包含：
 * - 分组类型（1-邀请组，2-公开组）
 * - 分组名称
 * - 该分组下的球队列表
 * - 球队总数
 */
@Data
public class TeamGroupVO {
    /** 组别：1-邀请组，2-公开组 */
    private Integer groupType;

    /** 分组名称 */
    private String groupName;

    /** 球队列表 */
    private List<TeamBriefVO> teams;

    /** 该分组球队总数 */
    private Integer totalCount;
}
