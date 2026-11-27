package com.ruoyi.project.game.organize.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import javax.persistence.*;
import java.util.List;
import java.util.Map;

/**
 * 组织比赛实体类 - 重新设计为包含前备注、球队数组和后备注的结构
 */
@Data
@Table(name = "sta_organize_game")
@TableName("sta_organize_game")
public class StaOrganizeGameEntity extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 前备注
     */
    @Column(name = "pre_remark", length = 500)
    private String preRemark;

    /**
     * 球队数组（JSON格式存储）
     * 包含一个或多个球队信息
     */
    @Column(name = "teams", columnDefinition = "JSON")
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> teams;

    /**
     * 后备注
     */
    @Column(name = "post_remark", length = 500)
    private String postRemark;
    
    /**
     * 状态（0-未收单，1-已收单）
     */
    @Column(name = "status")
    private Integer status;
    
    /**
     * 是否隐藏（false-否，true-是）
     */
    @Column(name = "is_hide")
    private Boolean isHide;

    /** 发布用户ID（账号数据隔离：每账号只能看/管理自己的约赛） */
    @Column(name = "user_id")
    private Long userId;

    /** 发布用户手机号（便于前端直接展示发布人） */
    @Column(name = "user_phone", length = 20)
    private String userPhone;

    /** 用户二维码（联系方式图片URL，发布时自动从该用户最新模板填充） */
    @Column(name = "user_qrcode", length = 500)
    private String userQrcode;

// getter/setter 省略

    // ==================== 搜索条件字段（数据库已有列，用于列表查询过滤） ====================

    /** 比赛时间段（搜索条件：精确匹配，如 "19:00-21:00"） */
    @Column(name = "game_time", length = 32)
    private String gameTime;

    /** 水平描述（搜索条件：模糊匹配） */
    @Column(name = "level", length = 32)
    private String level;

    /** 场地（搜索条件：模糊匹配） */
    @Column(name = "venue", length = 255)
    private String venue;

    /** 发布时间描述（刚刚/1分钟前/1小时前/昨天/…，非数据库字段） */
    @TableField(exist = false)
    private String publishTimeDesc;
}
