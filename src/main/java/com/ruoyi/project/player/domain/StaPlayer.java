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

    /** 职位：1-球员，2-领队，3-教练，4-球员兼教练，5-球员兼领队，6-领队兼教练 */
    private Integer role;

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
