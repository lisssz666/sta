package com.ruoyi.project.mahjong.quiz.domain.vo;

import lombok.Data;

/** 单个瓦片视图对象（code + imageUrl） */
@Data
public class TileVO {

    /** 牌编码（如 1m） */
    private String code;

    /** 牌面图片完整URL */
    private String imageUrl;

    public TileVO() {}

    public TileVO(String code, String imageUrl) {
        this.code = code;
        this.imageUrl = imageUrl;
    }
}
