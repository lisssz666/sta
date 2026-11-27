package com.ruoyi.project.mahjong.tile.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.mahjong.tile.domain.MahjongTileDict;
import com.ruoyi.project.mahjong.tile.mapper.MahjongTileDictMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * 麻将牌字典 Controller
 * 管理 code ↔ imageUrl 固定映射
 */
@RestController
@RequestMapping("/mahjong/tile/dict")
public class MahjongTileDictController extends BaseController {

    @Autowired
    private MahjongTileDictMapper mapper;

    /** 查询牌字典列表（按 sort 升序） */
    @GetMapping("/list")
    public AjaxResult list() {
        List<MahjongTileDict> list = mapper.selectList(
                new QueryWrapper<MahjongTileDict>().orderByAsc("sort"));
        return AjaxResult.success(list);
    }

    /** 根据 code 查询单张牌 */
    @GetMapping("/getByCode")
    public AjaxResult getByCode(String code) {
        if (code == null || code.isEmpty()) {
            return AjaxResult.error("code不能为空");
        }
        return AjaxResult.success(mapper.selectByCode(code));
    }

    /** 新增牌字典 */
    @PostMapping("/add")
    public AjaxResult add(@RequestBody MahjongTileDict entity) {
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        return toAjax(mapper.insert(entity));
    }

    /** 更新牌字典 */
    @PutMapping("/updateById")
    public AjaxResult update(@RequestBody MahjongTileDict entity) {
        entity.setUpdateTime(new Date());
        return toAjax(mapper.updateById(entity));
    }

    /** 根据ID删除牌字典 */
    @DeleteMapping("/deleteById")
    public AjaxResult delete(Long id) {
        return toAjax(mapper.deleteById(id));
    }
}
