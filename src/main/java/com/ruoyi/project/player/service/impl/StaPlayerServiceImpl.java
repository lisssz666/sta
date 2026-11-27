package com.ruoyi.project.player.service.impl;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.project.player.domain.vo.TeamWithPlayersVO;
import com.ruoyi.project.statistic.domain.StaPlayerStatistic;
import com.ruoyi.project.statistic.service.impl.StaPlayerStatisticServiceImpl;
import com.ruoyi.project.team.domain.StaTeam;
import com.ruoyi.project.team.mapper.StaTeamMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.ruoyi.project.player.mapper.StaPlayerMapper;
import com.ruoyi.project.player.domain.StaPlayer;
import com.ruoyi.project.player.service.IStaPlayerService;
import org.springframework.web.multipart.MultipartFile;

/**
 * 运动员信息Service业务层处理
 * 
 * @author ruoyi
 * @date 2023-03-28
 */
@Service
public class StaPlayerServiceImpl implements IStaPlayerService 
{

    //文件上传路径
    @Value("${spring.upload.path}")
    private String uploadImgPath;

    //文件上传路径
    @Value("${spring.upload.server}")
    private String server;

    @Autowired
    private StaPlayerMapper staPlayerMapper;

    @Autowired
    private StaTeamMapper staTeamMapper;

    /**
     * 查询运动员信息
     * 
     * @param id 运动员信息主键
     * @return 运动员信息
     */
    @Override
    public StaPlayer selectStaPlayerById(Long id)
    {
        return Optional.ofNullable(staPlayerMapper.selectStaPlayerById(id))
                .map(player -> {
                    String logoPath = player.getLogoPath();
                    player.setLogoPath(server + "/" + logoPath);
                    String insurancePath = player.getInsuranceCertificatePath();
                    if (insurancePath != null && !insurancePath.isEmpty()) {
                        player.setInsuranceCertificatePath(server + "/" + insurancePath);
                    }
                    return player;
                })
                .orElse(null);
    }

    /**
     * 查询运动员信息列表
     * 
     * @param staPlayer 运动员信息
     * @return 运动员信息
     */
    @Override
    public List<StaPlayer> selectStaPlayerList(StaPlayer staPlayer)
    {
        List<StaPlayer> staPlayers = staPlayerMapper.selectStaPlayerList(staPlayer);
        // 使用Stream API更新leagueLogoPath
        return staPlayers.stream()
                .peek(sta -> {
                    String logoPath = sta.getLogoPath();
                    logoPath = server + "/" + logoPath;
                    sta.setLogoPath(logoPath);
                    String insurancePath = sta.getInsuranceCertificatePath();
                    if (insurancePath != null && !insurancePath.isEmpty()) {
                        sta.setInsuranceCertificatePath(server + "/" + insurancePath);
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * 新增运动员信息
     * 
     * @param staPlayer 运动员信息
     * @return 结果
     */
    @Override
    public Long insertStaPlayer(StaPlayer staPlayer) throws IOException {
        staPlayer.setCreateTime(DateUtils.getNowDate());
        MultipartFile logo = staPlayer.getLogo();
        System.out.print("球员logo文件 ： "+logo);
        if (logo != null)
        {
            String path = FileUploadUtils.upload(uploadImgPath, logo);
            staPlayer.setLogoPath(path);
        }
        
        MultipartFile insuranceCertificate = staPlayer.getInsuranceCertificate();
        if (insuranceCertificate != null)
        {
            String insurancePath = FileUploadUtils.upload(uploadImgPath, insuranceCertificate);
            staPlayer.setInsuranceCertificatePath(insurancePath);
        }
        
        staPlayerMapper.insertStaPlayer(staPlayer);
        return staPlayer.getId();
    }

    /**
     * 修改运动员信息
     * 
     * @param staPlayer 运动员信息
     * @return 结果
     */
    @Override
    public int updateStaPlayer(StaPlayer staPlayer)
    {
        if (staPlayer.getIdStr() != null  && !staPlayer.getIdStr().isEmpty()){
            String idStr = staPlayer.getIdStr();
            Long i = Long.valueOf(idStr);
            staPlayer.setId(i);
        }
        staPlayer.setUpdateTime(DateUtils.getNowDate());
        
        MultipartFile logo = staPlayer.getLogo();
        if (logo != null)
        {
            try {
                String path = FileUploadUtils.upload(uploadImgPath, logo);
                staPlayer.setLogoPath(path);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        
        MultipartFile insuranceCertificate = staPlayer.getInsuranceCertificate();
        if (insuranceCertificate != null)
        {
            try {
                String insurancePath = FileUploadUtils.upload(uploadImgPath, insuranceCertificate);
                staPlayer.setInsuranceCertificatePath(insurancePath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        
        return staPlayerMapper.updateStaPlayer(staPlayer);
    }

    /**
     * 批量删除运动员信息
     * 
     * @param ids 需要删除的运动员信息主键
     * @return 结果
     */
    @Override
    public int deleteStaPlayerByIds(Long[] ids)
    {
        return staPlayerMapper.deleteStaPlayerByIds(ids);
    }

    /**
     * 删除运动员信息信息
     * 
     * @param id 运动员信息主键
     * @return 结果
     */
    @Override
    public int deleteStaPlayerById(Long id)
    {
        return staPlayerMapper.deleteStaPlayerById(id);
    }

    /**
     * 根据组别和联赛查询球队及其球员信息
     * 
     * @param groupType 组别：0-全部，1-邀请组，2-公开组
     * @param leagueId 联赛ID（可选，为null时不筛选联赛）
     * @return 球队及球员信息列表
     * 
     * 执行流程：
     * 1. 按组别和联赛查询球队列表
     * 2. 收集所有球队ID，批量查询球员（1次SQL，避免N+1问题）
     * 3. 按球队ID分组球员，组装VO返回
     */
    @Override
    public List<TeamWithPlayersVO> selectTeamsWithPlayersByGroupType(Integer groupType, Long leagueId) {
        // 步骤1：按组别和联赛查询球队列表
        StaTeam query = new StaTeam();
        if (groupType != null && groupType != 0) {
            query.setGroupType(groupType);
        }
        if (leagueId != null) {
            query.setLeagueId(leagueId);
        }
        List<StaTeam> teams = staTeamMapper.selectStaTeamList(query);
        if (teams.isEmpty()) {
            return Collections.emptyList();
        }

        // 步骤2：收集所有球队ID，批量查询球员（1次SQL）
        List<Long> teamIds = teams.stream().map(StaTeam::getId).collect(Collectors.toList());
        List<StaPlayer> allPlayers = staPlayerMapper.selectPlayersByTeamIds(teamIds);

        // 步骤3：按球队ID分组球员
        Map<Long, List<StaPlayer>> playerMap = allPlayers.stream()
                .collect(Collectors.groupingBy(StaPlayer::getTeamId));

        // 步骤4：组装球队及球员VO,并返回
        // 每个球队的球员列表根据球员ID排序
        return teams.stream().map(team -> {
            TeamWithPlayersVO vo = new TeamWithPlayersVO();
            vo.setTeamId(team.getId());
            vo.setTeamName(team.getTeamTitle());
            vo.setTeamLogo(buildLogoUrl(team.getTeamLogoPath()));
            vo.setTeamColor(team.getHomeColor());
            vo.setCoach(team.getCoachName());
            vo.setLeaderName(team.getLeaderName());
            vo.setLeaderPhone(team.getLeaderPhone());
            vo.setTeamIntroduction(team.getTeamIntroduction());
            vo.setGroupType(convertGroupTypeToString(team.getGroupType()));

            // 转换球员列表为VO
            List<StaPlayer> players = playerMap.getOrDefault(team.getId(), Collections.emptyList());
            vo.setPlayers(players.stream().map(this::convertToPlayerVO).collect(Collectors.toList()));

            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 将组别数字转换为中文字符串
     * 0-全部，1-邀请组，2-公开组
     */
    private String convertGroupTypeToString(Integer groupType) {
        if (groupType == null) return "未知";
        switch (groupType) {
            case 0: return "无组别";
            case 1: return "邀请组";
            case 2: return "公开组";
            case 3: return "企业组";
            case 4: return "跨境组";
            case 5: return "甲组";
            case 6: return "乙组";
            case 7: return "机关组";
            case 8: return "女子组‌";
            case 9: return "社会组";
            case 10: return "学生组";
            case 11: return "A组";
            case 12: return "B组";
            case 13: return "C组";
            case 14: return "D组";
            default: return "全部";
        }
    }

    /**
     * 拼接Logo完整URL
     */
    private String buildLogoUrl(String path) {
        return (path != null && !path.isEmpty()) ? server + "/" + path : null;
    }

    /**
     * 将球员实体转换为PlayerVO
     */
    private TeamWithPlayersVO.PlayerVO convertToPlayerVO(StaPlayer player) {
        TeamWithPlayersVO.PlayerVO vo = new TeamWithPlayersVO.PlayerVO();
        vo.setId(player.getId());
        vo.setTeamId(player.getTeamId());
        vo.setLogoPath(buildLogoUrl(player.getLogoPath()));
        vo.setName(player.getName());
        vo.setJerseyNumber(player.getJerseyNumber());
        vo.setWeight(player.getWeight());
        vo.setHeight(player.getHeight());
        vo.setPosition(player.getPosition());
        vo.setPhoneNumber(player.getPhoneNumber());
        vo.setRole(player.getRole());
        return vo;
    }

}
