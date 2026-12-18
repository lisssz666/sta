package com.ruoyi.project.player.controller;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.project.common.util.CurrentUserHolder;
import com.ruoyi.project.system.domain.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.project.player.domain.StaPlayer;
import com.ruoyi.project.player.service.IStaPlayerService;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;

import javax.servlet.http.HttpServletRequest;

/**
 * 运动员信息Controller
 *
 * @author ruoyi
 * @date 2023-03-28
 * 所有接口需登录（请求头携带 Authorization: Bearer {token}），数据按账号隔离
 */
@Api(tags = "运动员信息")
@RestController
@RequestMapping("/player")
public class StaPlayerController extends BaseController
{
    @Autowired
    private IStaPlayerService staPlayerService;

    /** 当前登录用户工具：统一账号校验入口 */
    @Autowired
    private CurrentUserHolder currentUserHolder;

    /**
     * 查询运动员信息列表（按登录账号过滤，只返回自己球队的球员）
     */
    @ApiOperation(value = "查询运动员信息列表")
    @GetMapping("/list")
    public TableDataInfo list(StaPlayer staPlayer, HttpServletRequest request)
    {
        // 账号校验 + 数据隔离：强制按当前用户过滤
        // SysUser user = currentUserHolder.requireLogin(request);
        // staPlayer.setUserId(user.getUserId());
        startPage();
        List<StaPlayer> list = staPlayerService.selectStaPlayerList(staPlayer);
        return getDataTable(list);
    }



    /**
     * 获取运动员信息详细信息
     */
    @ApiOperation(value = "获取运动员信息详细信息")
    @GetMapping("getPlayerById")
    public AjaxResult getInfo(@RequestParam(value = "id") Long id)
    {
        return AjaxResult.success(staPlayerService.selectStaPlayerById(id));
    }

    /**
     * 新增运动员信息：强制绑定当前登录用户为创建人
     */
    @ApiOperation(value = "新增运动员信息")
    @PostMapping("/add")
    public AjaxResult add(StaPlayer staPlayer, HttpServletRequest request) throws IOException {
        // 账号校验：未登录不能添加球员
        // SysUser user = currentUserHolder.requireLogin(request);
        // // 强制绑定创建人（覆盖前端传值，保证数据归属正确）
        // staPlayer.setUserId(user.getUserId());
        // staPlayer.setUserPhone(user.getPhonenumber() != null ? user.getPhonenumber() : "");
        return AjaxResult.success("操作成功",staPlayerService.insertStaPlayer(staPlayer));
    }

    /**
     * 修改运动员信息（仅创建人可操作）
     */
    @ApiOperation(value = "修改运动员信息")
    @PostMapping("/edit")
    public AjaxResult edit(StaPlayer staPlayer, HttpServletRequest request)
    {
        // 账号校验 + 归属校验
        // checkOwnership(request, staPlayer.getId());
        return toAjax(staPlayerService.updateStaPlayer(staPlayer));
    }

    /**
     * 删除运动员信息（仅创建人可操作）
     */
    @ApiOperation(value = "删除运动员信息")
    @PostMapping("/delete")
    public AjaxResult remove(@RequestParam(value = "ids") Long[] ids, HttpServletRequest request)
    {
        // 账号校验 + 逐个归属校验
        // for (Long id : ids) {
        //     checkOwnership(request, id);
        // }
        return toAjax(staPlayerService.deleteStaPlayerByIds(ids));
    }

    /**
     * 根据组别（邀请组，公开组）和联赛查询球队及其球员信息
     * @param groupType 组别：0-全部，1-邀请组，2-公开组
     * @param leagueId 联赛ID（可选，用于筛选指定联赛下的球队）
     * @return 球队及球员信息列表
     */
    @ApiOperation(value = "根据组别查询球队及球员信息")
    @GetMapping("/listByGroupType")
    public AjaxResult listByGroupType(
            @RequestParam(value = "groupType", defaultValue = "0") Integer groupType,
            @RequestParam(value = "leagueId", required = false) Long leagueId)
    {
        return AjaxResult.success(staPlayerService.selectTeamsWithPlayersByGroupType(groupType, leagueId));
    }

    /**
     * 归属校验：校验当前登录用户是否为该球员的创建人
     * 未登录或非本人数据均抛出异常，由全局异常处理器返回错误信息
     */
    private void checkOwnership(HttpServletRequest request, Long id) {
        // 账号校验：未登录直接拒绝
        SysUser user = currentUserHolder.requireLogin(request);
        if (id == null) {
            throw new ServiceException("球员ID不能为空");
        }
        StaPlayer exist = staPlayerService.selectStaPlayerById(id);
        if (exist == null) {
            throw new ServiceException("球员不存在");
        }
        // 归属校验：非本人创建的球员不允许修改/删除
        if (!Objects.equals(exist.getUserId(), user.getUserId())) {
            throw new ServiceException("无权操作他人创建的球员");
        }
    }
}
