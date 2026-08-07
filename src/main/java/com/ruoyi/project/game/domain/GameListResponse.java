package com.ruoyi.project.game.domain;

import lombok.Data;

import java.util.List;

@Data
public class GameListResponse {

    private Long leagueId;

    private String leagueName;

    private String leagueLogoPath;

    private List<DateGroup> dateGroups;

}
