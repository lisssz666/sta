package com.ruoyi.project.game.address.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.framework.web.domain.BaseEntity;
import lombok.Data;

import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Table(name = "sta_game_address")
public class GameAddress extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long leagueId;
    private String venueName;
    private String location;
    private String gameAddr;

    /** 记录创建时间（对应数据库 created_at 列） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Column(name = "created_at", updatable = false)
    private Date createdAt;

    /** 创建用户ID（账号数据隔离：每账号只能看/管理自己添加的场地） */
    @Column(name = "user_id")
    private Long userId;

    /** 创建用户手机号（便于前端展示） */
    @Column(name = "user_phone", length = 20)
    private String userPhone;
}
