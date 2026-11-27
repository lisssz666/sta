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
 * 约赛模板实体类
 * 用于保存常用的约赛配置模板，方便快速发起约赛
 * 注：持久层走MyBatis（Mapper XML），不启用JPA @Entity
 */
@Data
@Table(name = "sta_organize_game_template")
@TableName("sta_organize_game_template")
public class StaOrganizeGameTemplateEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 备注 */
    @Column(name = "remark", length = 500)
    private String remark;

    /** 状态（0-启用，1-禁用） */
    @Column(name = "status")
    private Integer status;

    /** 前备注 */
    @Column(name = "pre_remark", length = 500)
    private String preRemark;

    /** 球队数组（JSON格式存储），由MyBatis JacksonTypeHandler处理 */
    @Column(name = "teams", columnDefinition = "JSON")
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> teams;

    /** 后备注 */
    @Column(name = "post_remark", length = 500)
    private String postRemark;

    /** 用户ID */
    @Column(name = "user_id")
    private Long userId;

    /** 用户手机号 */
    @Column(name = "user_phone", length = 20)
    private String userPhone;

    /** 用户二维码（联系方式图片URL，上传后自动同步到该用户所有模板和约赛） */
    @Column(name = "user_qrcode", length = 500)
    private String userQrcode;

    /** 模板类型（0-自定义，1-球队约赛模板，2-球馆约赛模板） */
    @Column(name = "template_type")
    private Integer templateType;
}
