package com.ruoyi.project.mahjong.tile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.mahjong.tile.domain.MahjongTileDict;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 麻将牌字典 Mapper */
@Mapper
public interface MahjongTileDictMapper extends BaseMapper<MahjongTileDict> {

    /** 根据 code 查询（唯一） */
    MahjongTileDict selectByCode(@Param("code") String code);

    /** 批量根据 code 查询 */
    List<MahjongTileDict> selectByCodes(@Param("codes") List<String> codes);
}
