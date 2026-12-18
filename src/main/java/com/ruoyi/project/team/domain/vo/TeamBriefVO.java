package com.ruoyi.project.team.domain.vo;

import lombok.Data;

/**
 * 球队简要信息VO
 * 
 * 用于分组列表中展示球队基本信息，包含：
 * - 球队ID、名称、Logo、球衣颜色
 * - 球员数量、约赛成单总场次、城市
 */
@Data
public class TeamBriefVO {
    /** 球队ID */
    private Long id;

    /** 球队名 */
    private String teamTitle;

    /** 球队Logo路径（完整URL） */
    private String teamLogoPath;

    /** 主场球衣颜色 */
    private String homeColor;

    /** 客场球衣颜色 */
    private String awayColor;

    /** 球员人数 */
    private Integer memberCount;

    /** 约赛成单总场次 */
    private String gameOrderCount;

    /** 所属城市 */
    private String city;

    /** 校验码 */
    private String verifyCode;

    /** 限制人数（取联赛信息 maxTeamPlayers） */
    private Integer capacity;
}
