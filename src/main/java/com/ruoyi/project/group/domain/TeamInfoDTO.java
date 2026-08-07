package com.ruoyi.project.group.domain;

import lombok.Data;

@Data
public class TeamInfoDTO {

    private Long id;

    private Long teamId;

    private String teamName;

    private String teamLogo;

    private Integer score;

    private Integer conceded;

    private Integer wins;

    private Integer losses;

    private Integer gamesPlayed;

    private String winloss;

    private Integer goal;

    private Integer integral;

    private Integer ranking;

    private String searchValue;

    private String remark;
}
