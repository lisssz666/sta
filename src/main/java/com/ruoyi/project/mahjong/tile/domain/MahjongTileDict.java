package com.ruoyi.project.mahjong.tile.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import javax.persistence.*;

/**
 * 麻将牌字典实体
 * 存储 code ↔ imageUrl 固定映射，所有题库瓦片引用只存 code
 */
@Data
@Table(name = "mahjong_tile_dict")
@TableName("mahjong_tile_dict")
public class MahjongTileDict extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 牌编码（如 1m/9m/东/中） */
    @Column(name = "code", length = 10, nullable = false)
    private String code;

    /** 牌中文名（如 一万/红中） */
    @Column(name = "name", length = 20)
    private String name;

    /** 牌面图片完整URL */
    @Column(name = "image_url", length = 500, nullable = false)
    private String imageUrl;

    /** 排序号 */
    @Column(name = "sort")
    private Integer sort;
}
