package com.ruoyi.project.mahjong.vip.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.project.mahjong.vip.domain.MahjongVipOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MahjongVipOrderMapper extends BaseMapper<MahjongVipOrder> {

    MahjongVipOrder selectByOrderNo(@Param("orderNo") String orderNo);
}
