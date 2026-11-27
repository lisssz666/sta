package com.ruoyi.project.player.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 球队及球员信息VO
 * 用于返回按组别查询的球队和其下球员信息
 */
@Data
public class TeamWithPlayersVO {

    /** 球队ID */
    private Long teamId;

    /** 球队名称 */
    private String teamName;

    /** 球队Logo完整URL */
    private String teamLogo;

    /** 球队颜色 */
    private String teamColor;

    /** 教练姓名 */
    private String coach;

    /** 领队姓名 */
    private String leaderName;

    /** 领队电话 */
    private String leaderPhone;

    /** 球队简介 */
    private String teamIntroduction;

    /** 组别：0-全部，1-邀请组，2-公开组 */
    private String groupType;

    /** 球员列表 */
    private List<PlayerVO> players;

    /**
     * 球员信息VO
     */
    @Data
    public static class PlayerVO {
        /** 球员ID */
        private Long id;

        /** 所属球队ID */
        private Long teamId;

        /** 球员头像完整URL */
        private String logoPath;

        /** 球员姓名 */
        private String name;

        /** 球衣号码 */
        private Integer jerseyNumber;

        /** 体重 */
        private String weight;

        /** 身高 */
        private String height;

        /** 位置 */
        private String position;

        /** 手机号 */
        private String phoneNumber;
        /** 职位：0-球员，1-领队，2-主教练，3-教练，4-球员兼教练，5-球员兼领队，6-领/教兼球员 */
        private String role;
    }
}
