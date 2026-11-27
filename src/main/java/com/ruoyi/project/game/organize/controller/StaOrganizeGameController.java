package com.ruoyi.project.game.organize.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.project.common.util.CurrentUserHolder;
import com.ruoyi.project.game.organize.domain.StaOrganizeGameEntity;
import com.ruoyi.project.game.organize.service.IStaOrganizeGameService;
import com.ruoyi.project.game.organize.util.RequestParamParser;
import com.ruoyi.project.system.domain.SysUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 组织比赛Controller
 * 支持新的数据结构：前备注、球队数组(JSON)、后备注
 * 所有接口需登录（请求头携带 Authorization: Bearer {token}），数据按账号隔离
 */
@RestController
@RequestMapping("/game/organize")
public class StaOrganizeGameController extends BaseController {
    @Autowired
    private IStaOrganizeGameService service;

    /** 当前登录用户工具：统一账号校验入口 */
    @Autowired
    private CurrentUserHolder currentUserHolder;

    /** 二维码图片上传路径（参照球队logo上传） */
    @org.springframework.beans.factory.annotation.Value("${spring.upload.path}")
    private String uploadImgPath;

    /**
     * 查询组织比赛列表（按登录账号过滤，只返回自己发布的约赛）
     * 返回包含前备注、球队数组和后备注的数据结构
     */
    @GetMapping("/list")
    public TableDataInfo list(StaOrganizeGameEntity entity, HttpServletRequest request) {
        try {
            startPage();
            // 调用Service层获取组织比赛列表
            List<StaOrganizeGameEntity> organizeGames = service.list(entity);

            // 返回分页数据
            return getDataTable(organizeGames);
        } catch (Exception e) {
            logger.error("查询组织比赛失败", e);
            TableDataInfo rspData = new TableDataInfo();
            rspData.setCode(500);
            rspData.setMsg("查询失败: " + e.getMessage());
            rspData.setData(new ArrayList<>());
            rspData.setTotal(0L);
            return rspData;
        }
    }

    @Autowired
    private ObjectMapper objectMapper;

    // 请求参数解析器实例
    private RequestParamParser requestParamParser;

    /**
     * 初始化方法，创建RequestParamParser实例
     */
    @Autowired
    public void init() {
        this.requestParamParser = new RequestParamParser(objectMapper);
    }

    /**
     * 新增组织比赛 - 万能方法
     * 支持JSON请求体、Form表单提交和URL参数
     * 支持上传二维码图片（multipart字段名 qrcodeFile，存文件路径到userQrcode）
     */
    @PostMapping("/add")
    public AjaxResult add(@RequestBody(required = false) Map<String, Object> jsonBody,
                          @RequestParam(required = false) Map<String, String> queryParams,
                          @RequestParam(value = "qrcodeFile", required = false) org.springframework.web.multipart.MultipartFile qrcodeFile,
                          @RequestHeader(required = false) String contentType,
                          HttpServletRequest request) {
         logger.info("新增组织比赛queryParams：{}", queryParams);

        try {
            // 账号校验：未登录不能发布约赛
            SysUser user = currentUserHolder.requireLogin(request);
            // 使用万能参数解析器解析请求参数
            Map<String, Object> requestData = requestParamParser.parseRequestParams(
                    jsonBody, queryParams, contentType, request);
            // 打印最终合并后的请求参数
            logger.info("新增组织比赛最终请求参数：{}", requestData);
            // 验证请求数据
            if (requestData.isEmpty()) {
                return AjaxResult.error("请求数据不能为空");
            }
            // 强制绑定当前登录用户为发布人（覆盖前端传值，保证数据归属正确）
            requestData.put("userId", user.getUserId());
            requestData.put("userPhone", user.getPhonenumber() != null ? user.getPhonenumber() : "");
            // 上传二维码图片，保存文件路径
            if (qrcodeFile != null && !qrcodeFile.isEmpty()) {
                requestData.put("userQrcode", FileUploadUtils.upload(uploadImgPath, qrcodeFile));
            }
            // 调用Service层添加组织比赛
            boolean saved = service.addOrganizeGame(requestData);
            if (saved) {
                return AjaxResult.success("保存成功");
            } else {
                return AjaxResult.error("保存失败");
            }
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("新增组织比赛失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 重发接口：将创建时间更新为当前时间（仅发布人可操作）
     */
    @PutMapping("/repostById")
    public AjaxResult repost(Long id, HttpServletRequest request) {
        try {
            // 账号校验 + 归属校验：只能重发自己发布的约赛
            checkOwnership(request, id);
            // 调用Service层重发组织比赛
            boolean updated = service.repostOrganizeGame(id);

            if (updated) {
                return AjaxResult.success("重发成功");
            } else {
                return AjaxResult.error("重发失败");
            }
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("重发组织比赛失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 更新状态（仅发布人可操作）
     */
    @PutMapping("/updateStatusById")
    public AjaxResult updateStatus(StaOrganizeGameEntity organizeGame, HttpServletRequest request) {
        try {
            // 验证请求数据
            if (organizeGame == null || organizeGame.getId() == null || organizeGame.getStatus() == null) {
                return AjaxResult.error("请求数据不完整，缺少id或status字段");
            }
            // 账号校验 + 归属校验
            checkOwnership(request, organizeGame.getId());

            // 调用Service层更新状态
            boolean updated = service.updateOrganizeGameStatus(organizeGame.getId(), organizeGame.getStatus());

            if (updated) {
                return AjaxResult.success("状态更新成功");
            } else {
                return AjaxResult.error("状态更新失败");
            }
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("修改组织比赛状态失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }
    
    /**
     * 约赛收单接口 - 更新特定球队的收单状态
     * @param id 组织比赛ID
     * @param teamId 球队ID
     * @param status 收单状态
     * @return 更新结果
     */
    @PutMapping("/updateOrganizeGameStatus")
    public AjaxResult updateOrganizeGameStatus(@RequestParam Long id,
                                               @RequestParam Long teamId,
                                               @RequestParam Integer status,
                                               HttpServletRequest request) {
        try {
            // 验证请求参数
            if (id == null || teamId == null || status == null) {
                return AjaxResult.error("请求参数不完整，缺少id、teamId或status");
            }
            // 账号校验 + 归属校验：只有发布人可以收单
            checkOwnership(request, id);

            // 调用Service层更新球队收单状态
            boolean updated = service.updateOrganizeGameStatus(id, teamId, status);
            
            if (updated) {
                return AjaxResult.success("球队收单状态更新成功");
            } else {
                return AjaxResult.error("球队收单状态更新失败");
            }
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("约赛收单失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 更新组织比赛 - 万能方法
     * 支持JSON请求体、Form表单提交和URL参数
     * 支持上传二维码图片（multipart字段名 qrcodeFile，存文件路径到userQrcode）
     */
    @PutMapping("/updateById")
    public AjaxResult update(@RequestBody(required = false) Map<String, Object> jsonBody,
                          @RequestParam(required = false) Map<String, String> queryParams,
                          @RequestParam(value = "qrcodeFile", required = false) org.springframework.web.multipart.MultipartFile qrcodeFile,
                          @RequestHeader(required = false) String contentType,
                          HttpServletRequest request) {
         logger.info("更新组织比赛queryParams：{}", queryParams);

        try {
            // 使用万能参数解析器解析请求参数
            Map<String, Object> requestData = requestParamParser.parseRequestParams(
                    jsonBody, queryParams, contentType, request);

            // 打印最终合并后的请求参数
            logger.info("更新组织比赛最终请求参数：{}", requestData);

            // 账号校验 + 归属校验：只能更新自己发布的约赛
            Object idObj = requestData.get("id");
            if (idObj == null) {
                return AjaxResult.error("ID不能为空");
            }
            checkOwnership(request, Long.valueOf(idObj.toString()));

            // 上传了新二维码图片 → 保存文件路径
            if (qrcodeFile != null && !qrcodeFile.isEmpty()) {
                requestData.put("userQrcode", FileUploadUtils.upload(uploadImgPath, qrcodeFile));
            }

            // 调用Service层更新组织比赛
            boolean updated = service.updateOrganizeGame(requestData);
            
            if (updated) {
                return AjaxResult.success("更新成功");
            } else {
                return AjaxResult.error("更新失败");
            }
        } catch (IllegalArgumentException e) {
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            logger.error("编辑组织比赛失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 删除组织比赛（仅发布人可操作）
     */
    @DeleteMapping("/deleteById")
    public AjaxResult delete(Long id, HttpServletRequest request) {
        try {
            // 账号校验 + 归属校验
            checkOwnership(request, id);
            return toAjax(service.removeById(id));
        } catch (Exception e) {
            logger.error("删除组织比赛失败", e);
            return AjaxResult.error("删除失败: " + e.getMessage());
        }
    }

    /**
     * 归属校验：校验当前登录用户是否为该约赛的发布人
     * 未登录或非本人数据均抛出异常，由各接口统一捕获返回错误信息
     */
    private void checkOwnership(HttpServletRequest request, Long id) {
        // 账号校验：未登录直接拒绝
        SysUser user = currentUserHolder.requireLogin(request);
        if (id == null) {
            throw new IllegalArgumentException("ID不能为空");
        }
        StaOrganizeGameEntity exist = service.getById(id);
        if (exist == null) {
            throw new IllegalArgumentException("约赛记录不存在");
        }
        // 归属校验：非本人发布的约赛不允许修改/删除
        if (!Objects.equals(exist.getUserId(), user.getUserId())) {
            throw new IllegalArgumentException("无权操作他人发布的约赛");
        }
    }
}
