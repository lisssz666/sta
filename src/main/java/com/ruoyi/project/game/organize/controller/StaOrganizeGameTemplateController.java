package com.ruoyi.project.game.organize.controller;

import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;
import com.ruoyi.project.common.util.CurrentUserHolder;
import com.ruoyi.project.game.organize.domain.StaOrganizeGameTemplateEntity;
import com.ruoyi.project.game.organize.service.IStaOrganizeGameTemplateService;
import com.ruoyi.project.system.domain.SysUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 约赛模板Controller
 * 所有接口需登录（请求头携带 Authorization: Bearer {token}），数据按账号隔离
 */
@RestController
@RequestMapping("/game/organize/template")
public class StaOrganizeGameTemplateController extends BaseController {

    @Autowired
    private IStaOrganizeGameTemplateService service;

    /** 当前登录用户工具：统一账号校验入口 */
    @Autowired
    private CurrentUserHolder currentUserHolder;

    /** 二维码图片上传路径（参照球队logo上传） */
    @Value("${spring.upload.path}")
    private String uploadImgPath;

    /** 查询模板列表（按登录账号过滤，只返回自己创建的模板，支持分页） */
    @GetMapping("/list")
    public TableDataInfo list(StaOrganizeGameTemplateEntity entity, HttpServletRequest request) {
        // 账号校验 + 数据隔离：强制按当前用户过滤
        SysUser user = currentUserHolder.requireLogin(request);
        entity.setUserId(user.getUserId());
        // 首次进入时补齐两个固定通用模板（须在 startPage 之前，否则会消耗分页参数）
        service.initDefaultTemplates(user.getUserId());
        startPage();
        List<StaOrganizeGameTemplateEntity> list = service.list(entity);
        return getDataTable(list);
    }

    /** 查询模板详情 */
    @GetMapping("/getById")
    public AjaxResult getById(Long id) {
        return AjaxResult.success(service.getById(id));
    }

    /**
     * 新增模板
     * 请求体：{ "preRemark": "...", "teams": [...], "postRemark": "..." }
     * 支持上传二维码图片（multipart字段名 qrcodeFile，存文件路径到userQrcode）
     * 发布人信息由服务端根据登录token强制注入，不信任前端传值
     */
    @PostMapping("/add")
    public AjaxResult add(@RequestBody(required = false) Map<String, Object> requestData,
                          @RequestParam(value = "qrcodeFile", required = false) MultipartFile qrcodeFile,
                          HttpServletRequest request) throws Exception {
        // 账号校验：未登录不能创建模板
        SysUser user = currentUserHolder.requireLogin(request);
        if (requestData == null) {
            requestData = new java.util.HashMap<>();
        }
        // 强制绑定创建人（覆盖前端传值，保证数据归属正确）
        requestData.put("userId", user.getUserId());
        requestData.put("userPhone", user.getPhonenumber() != null ? user.getPhonenumber() : "");
        // 上传二维码图片，保存文件路径
        if (qrcodeFile != null && !qrcodeFile.isEmpty()) {
            requestData.put("userQrcode", FileUploadUtils.upload(uploadImgPath, qrcodeFile));
        }
        return toAjax(service.save(requestData));
    }

    /**
     * 更新模板（仅创建人可操作）
     * 请求体：{ "id": 1, "preRemark": "...", "teams": [...], ... }（只传需更新的字段）
     * 支持上传二维码图片（multipart字段名 qrcodeFile）
     */
    @PutMapping("/updateById")
    public AjaxResult update(@RequestBody(required = false) Map<String, Object> requestData,
                             @RequestParam(value = "qrcodeFile", required = false) MultipartFile qrcodeFile,
                             HttpServletRequest request) throws Exception {
        if (requestData == null) {
            requestData = new java.util.HashMap<>();
        }
        // 归属校验：先取ID校验当前用户是否为创建人
        Object idObj = requestData.get("id");
        if (idObj == null) {
            return AjaxResult.error("ID不能为空");
        }
        checkOwnership(request, Long.valueOf(idObj.toString()));
        // 服务端强制回填发布人信息，防止越权篡改归属
        SysUser user = currentUserHolder.requireLogin(request);
        requestData.put("userId", user.getUserId());
        requestData.put("userPhone", user.getPhonenumber() != null ? user.getPhonenumber() : "");
        // 上传了新二维码图片 → 保存文件路径（Service会同步到该用户所有模板）
        if (qrcodeFile != null && !qrcodeFile.isEmpty()) {
            requestData.put("userQrcode", FileUploadUtils.upload(uploadImgPath, qrcodeFile));
        }
        return toAjax(service.updateById(requestData));
    }

    /** 删除模板（仅创建人可操作） */
    @DeleteMapping("/deleteById")
    public AjaxResult delete(Long id, HttpServletRequest request) {
        // 账号校验 + 归属校验
        checkOwnership(request, id);
        return toAjax(service.removeById(id));
    }

    /**
     * 归属校验：校验当前登录用户是否为该模板的创建人
     * 未登录或非本人数据均抛出异常，由全局异常处理器返回错误信息
     */
    private void checkOwnership(HttpServletRequest request, Long id) {
        // 账号校验：未登录直接拒绝
        SysUser user = currentUserHolder.requireLogin(request);
        if (id == null) {
            throw new com.ruoyi.common.exception.ServiceException("模板ID不能为空");
        }
        StaOrganizeGameTemplateEntity exist = service.getById(id);
        if (exist == null) {
            throw new com.ruoyi.common.exception.ServiceException("模板不存在");
        }
        // 归属校验：非本人创建的模板不允许修改/删除
        if (!Objects.equals(exist.getUserId(), user.getUserId())) {
            throw new com.ruoyi.common.exception.ServiceException("无权操作他人创建的模板");
        }
    }
}
