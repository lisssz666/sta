package com.ruoyi.project.team.controller;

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
import com.ruoyi.framework.aspectj.lang.annotation.Log;
import com.ruoyi.framework.aspectj.lang.enums.BusinessType;
import com.ruoyi.project.team.domain.StaTeam;
import com.ruoyi.project.team.service.IStaTeamService;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;

import javax.servlet.http.HttpServletRequest;

/**
 * 球队信息Controller
 *
 * @author ruoyi
 * @date 2023-03-28
 * 所有接口需登录（请求头携带 Authorization: Bearer {token}），数据按账号隔离
 */
@Api(tags = "球队信息")
@RestController
@RequestMapping("/team")
public class StaTeamController extends BaseController
{
    @Autowired
    private IStaTeamService staTeamService;

    /** 当前登录用户工具：统一账号校验入口 */
    @Autowired
    private CurrentUserHolder currentUserHolder;

    /**
     * 查询球队信息列表（按登录账号过滤，只返回自己创建的球队）
     */
    @ApiOperation(value = "查询球队信息列表")
    @GetMapping("/list")
    public TableDataInfo list(StaTeam staTeam, HttpServletRequest request)
    {
        String token = request.getHeader("Authorization");
        logger.info("list 是否获取到token: {}, token={}", token != null && !token.isEmpty(), token);
        // 账号校验 + 数据隔离：强制按当前用户过滤
        SysUser user = currentUserHolder.requireLogin(request);
        staTeam.setUserId(user.getUserId());
        startPage();
        List<StaTeam> list = staTeamService.selectStaTeamList(staTeam);
        return getDataTable(list);
    }

    /**
     * 获取球队信息详细信息
     */
    @ApiOperation(value = "获取球队信息详细信息")
    @GetMapping(value = "/getTeamById")
    public AjaxResult getInfo(Long id)
    {
        return AjaxResult.success(staTeamService.selectStaTeamById(id));
    }

    /**
     * 新增球队信息：强制绑定当前登录用户为创建人
     */
    @ApiOperation(value = "新增球队信息")
    @PostMapping("/add")
    public AjaxResult add(StaTeam staTeam, HttpServletRequest request) throws IOException
    {
        String token = request.getHeader("Authorization");
        logger.info("add 是否获取到token: {}, token={}", token != null && !token.isEmpty(), token);
        // 账号校验：未登录不能创建球队
        SysUser user = currentUserHolder.requireLogin(request);
        // 强制绑定创建人（覆盖前端传值，保证数据归属正确）
        staTeam.setUserId(user.getUserId());
        staTeam.setUserPhone(user.getPhonenumber() != null ? user.getPhonenumber() : "");
        return AjaxResult.success(staTeamService.insertStaTeam(staTeam));
    }

    /**
     * 修改球队信息（仅创建人可操作）
     */
    @ApiOperation(value = "修改球队信息")
    @PutMapping("/edit")
    public AjaxResult edit(StaTeam staTeam, HttpServletRequest request) throws IOException
    {
        // 账号校验 + 归属校验
        checkOwnership(request, staTeam.getId());
        return toAjax(staTeamService.updateStaTeam(staTeam));
    }

    /**
     * 删除球队信息（仅创建人可操作）
     */
    @ApiOperation(value = "删除球队信息")
    @PostMapping("/delete")
    public AjaxResult remove(@RequestParam(value = "ids") Long[] ids, HttpServletRequest request)
    {
        // 账号校验 + 逐个归属校验
        for (Long id : ids) {
            checkOwnership(request, id);
        }
        return toAjax(staTeamService.deleteStaTeamByIds(ids));
    }

    /**
     * 按组别查询球队分组列表
     * 返回按组别（邀请组/公开组）分组的球队信息
     *
     * @param leagueId 联赛ID（可选，为null时查全部）
     * @param groupType 组别：0-全部（默认），1-邀请组，2-公开组
     * @return 分组结果
     */
    @ApiOperation(value = "按组别查询球队分组列表")
    @GetMapping("/groupList")
    public AjaxResult groupList(
            @RequestParam(value = "leagueId", required = false) Long leagueId,
            @RequestParam(value = "groupType", required = false, defaultValue = "0") Integer groupType)
    {
        return AjaxResult.success(staTeamService.selectTeamGroups(leagueId, groupType));
    }

    /**
     * 归属校验：校验当前登录用户是否为该球队的创建人
     * 未登录或非本人数据均抛出异常，由全局异常处理器返回错误信息
     */
    private void checkOwnership(HttpServletRequest request, Long id) {
        // 账号校验：未登录直接拒绝
        SysUser user = currentUserHolder.requireLogin(request);
        if (id == null) {
            throw new ServiceException("球队ID不能为空");
        }
        StaTeam exist = staTeamService.selectStaTeamById(id);
        if (exist == null) {
            throw new ServiceException("球队不存在");
        }
        // 归属校验：非本人创建的球队不允许修改/删除
        if (!Objects.equals(exist.getUserId(), user.getUserId())) {
            throw new ServiceException("无权操作他人创建的球队");
        }
    }
}
