package com.ruoyi.project.mahjong.quiz.domain.vo;

import lombok.Data;

/** 选项视图对象 */
@Data
public class OptionVO {

    /** 选项标识（A/B/C/D） */
    private String key;

    /** 该选项对应的瓦片 */
    private TileVO tile;
}
