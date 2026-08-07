package com.ruoyi.project.group.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 球队行数据DTO
 * 代表表格中一行数据，包含球队信息和与其他球队的比分
 */
@Data
public class TeamRowDTO {
    
    /** 球队ID */
    private Long teamId;
    
    /** 球队名称 */
    private String teamName;
    
    /** 球队Logo */
    private String teamLogo;
    
    /** 与其他球队的比分数组，顺序与headers中的球队顺序对应 */
    private List<String> scores;
    
    /** 胜负，格式："胜场数/负场数"，如 "2/1" */
    private String winloss;
    
    /** 净胜分 */
    private Integer goal;
    
    /** 积分 */
    private Integer integral;
    
    /** 排名 */
    private Integer ranking;
}
