package com.ruoyi.project.game.address.controller;

import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.project.common.util.CurrentUserHolder;
import com.ruoyi.project.game.address.domain.GameAddress;
import com.ruoyi.project.game.address.service.GameAddressService;
import com.ruoyi.project.system.domain.SysUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;

/**
 * 场地Controller
 * 所有接口需登录（请求头携带 Authorization: Bearer {token}），数据按账号隔离
 */
@RestController
@RequestMapping("/game/addresses")
public class GameAddressController extends BaseController {

    @Autowired
    private GameAddressService service;

    /** 当前登录用户工具：统一账号校验入口 */
    @Autowired
    private CurrentUserHolder currentUserHolder;

    /** 查询场地列表（按登录账号过滤，只返回自己添加的场地） */
    @GetMapping("/list")
    public AjaxResult getAllGameAddresses(HttpServletRequest request) {
        try {
            // 账号校验 + 数据隔离
            SysUser user = currentUserHolder.requireLogin(request);
            return AjaxResult.success("查询成功", service.getAllGameAddresses(user.getUserId()));
        } catch (Exception e) {
            logger.error("查询场地列表失败", e);
            return AjaxResult.error("查询失败: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<GameAddress> getGameAddressById(@PathVariable Long id) {
        Optional<GameAddress> gameAddress = service.getGameAddressById(id);
        return gameAddress.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** 新增场地：强制绑定当前登录用户 */
    @PostMapping("/add")
    public AjaxResult createGameAddress(GameAddress gameAddress, HttpServletRequest request) {
        try {
            // 账号校验：未登录不能添加场地
            SysUser user = currentUserHolder.requireLogin(request);
            // 强制绑定创建人（覆盖前端传值）
            gameAddress.setUserId(user.getUserId());
            gameAddress.setUserPhone(user.getPhonenumber() != null ? user.getPhonenumber() : "");
            return AjaxResult.success("新增成功", service.createGameAddress(gameAddress));
        } catch (Exception e) {
            logger.error("新增场地失败", e);
            return AjaxResult.error("新增失败: " + e.getMessage());
        }
    }

    /** 删除场地（仅创建人可操作） */
    @DeleteMapping("/delete")
    public AjaxResult deleteGameAddress(Long id, HttpServletRequest request) {
        try {
            // 账号校验
            SysUser user = currentUserHolder.requireLogin(request);
            // 归属校验：只能删除自己添加的场地
            Optional<GameAddress> exist = service.getGameAddressById(id);
            if (!exist.isPresent()) {
                return AjaxResult.error("场地不存在");
            }
            if (!exist.get().getUserId().equals(user.getUserId())) {
                return AjaxResult.error("无权删除他人添加的场地");
            }
            service.deleteGameAddress(id);
            return toAjax(1);
        } catch (Exception e) {
            logger.error("删除场地失败", e);
            return AjaxResult.error("删除失败: " + e.getMessage());
        }
    }

    /** 按联赛查询场地（按登录账号过滤） */
    @GetMapping("/byLeagueId")
    public AjaxResult getByLeagueId(Long leagueId, HttpServletRequest request) {
        try {
            // 账号校验 + 数据隔离
            SysUser user = currentUserHolder.requireLogin(request);
            List<GameAddress> gameAddress = service.findByLeagueId(user.getUserId(), leagueId);
            return AjaxResult.success(gameAddress);
        } catch (Exception e) {
            logger.error("按联赛查询场地失败", e);
            return AjaxResult.error("查询失败: " + e.getMessage());
        }
    }
}
