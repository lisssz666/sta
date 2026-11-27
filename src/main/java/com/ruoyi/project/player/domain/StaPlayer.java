package com.ruoyi.project.player.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.framework.aspectj.lang.annotation.Excel;
import com.ruoyi.framework.web.domain.BaseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;

/**
 * 运动员信息对象 sta_player
 * 
 * @author ruoyi
 * @date 2023-03-28
 */
@Data
public class StaPlayer extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** id */
    private Long id;

    /** idStr */
    private String idStr;

    /** 所属球队id */
    private Long teamId;

    /** 创建用户ID（账号数据隔离：每账号只能看/管理自己球队的球员） */
    private Long userId;

    /** 创建用户手机号（便于前端展示） */
    private String userPhone;

    /** 当前报名人数（统计：该球员所属球队的报名球员数，排除占位"其他"球员，实时计算） */
    private Integer enrollCount;

    /** 球员logo */
    private MultipartFile logo;

    /** 球员logo路径 */
    private String logoPath;

    /** 球员姓名 */
    private String name;

    /** 球衣号码 */
    private Integer jerseyNumber;

    /** 体重（kg） */
    private String weight;

    /** 身高（cm） */
    private String height;

    /** 位置 */
    private String position;

    /** 手机号 */
    private String phoneNumber;

    /** 保险证明 */
    private MultipartFile insuranceCertificate;

    /** 保险证明路径 */
    private String insuranceCertificatePath;

    /** 职位：0-球员，1-"领队，2-主教练，3-教练，4-球员兼领队，5-球员兼教练，6-领/教兼球员 */
    private String role;

    /**
     * 覆盖父类的getCreateTime，用@JsonProperty强制序列化
     * 父类BaseEntity中createTime有@JsonIgnore，此处重写getter暴露给前端
     */
    @JsonProperty("createTime")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Override
    public Date getCreateTime() {
        return super.getCreateTime();
    }
}
