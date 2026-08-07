package com.ruoyi.project.game.domain;

import lombok.Data;

import java.util.List;

@Data
public class DateGroup {

    private String date;

    private String dateDesc;

    private String weekDay;

    private Integer totalMatches;

    private List<StaGame> matches;

}
