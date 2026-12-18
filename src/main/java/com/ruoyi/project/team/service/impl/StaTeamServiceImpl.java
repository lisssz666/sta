package com.ruoyi.project.team.service.impl;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.project.game.mapper.StaGameMapper;
import com.ruoyi.project.player.domain.StaPlayer;
import com.ruoyi.project.player.mapper.StaPlayerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.ruoyi.project.team.mapper.StaTeamMapper;
import com.ruoyi.project.team.domain.StaTeam;
import com.ruoyi.project.team.domain.vo.TeamBriefVO;
import com.ruoyi.project.team.domain.vo.TeamGroupResultVO;
import com.ruoyi.project.team.domain.vo.TeamGroupVO;
import com.ruoyi.project.team.service.IStaTeamService;
import com.ruoyi.project.match.domain.StaLeagueMatch;
import com.ruoyi.project.match.mapper.StaLeagueMatchMapper;
import org.springframework.web.multipart.MultipartFile;

/**
 * 球队信息Service业务层处理
 * 
 * @author ruoyi
 * @date 2023-03-28
 */
@Service
public class StaTeamServiceImpl implements IStaTeamService 
{

    //文件上传路径
    @Value("${spring.upload.path}")
    private String uploadImgPath;

    //服务器
    @Value("${spring.upload.server}")
    private String server;

    @Autowired
    private StaTeamMapper staTeamMapper;

    @Autowired
    private StaPlayerMapper staPlayerMapper;

    @Autowired
    private StaLeagueMatchMapper staLeagueMatchMapper;

    @Autowired
    private StaGameMapper staGameMapper;

    /**
     * 查询球队信息
     * 
     * @param id 球队信息主键
     * @return 球队信息
     */
    @Override
    public StaTeam selectStaTeamById(Long id)
    {
        return Optional.ofNullable(staTeamMapper.selectStaTeamById(id))
                .map(staTeam -> {
                    if (staTeam.getTeamLogoPath() != null && !staTeam.getTeamLogoPath().isEmpty()) {
                        staTeam.setTeamLogoPath(server + staTeam.getTeamLogoPath());
                    }
                    if (staTeam.getTeamPhotoPath() != null && !staTeam.getTeamPhotoPath().isEmpty()) {
                        staTeam.setTeamPhotoPath(server + staTeam.getTeamPhotoPath());
                    }
                    return staTeam;
                })
                .orElse(null);
    }

    /**
     * 查询球队信息列表
     * 
     * @param staTeam 球队信息
     * @return 球队信息
     */
    @Override
    public List<StaTeam> selectStaTeamList(StaTeam staTeam)
    {
        List<StaTeam> staTeams = staTeamMapper.selectStaTeamList(staTeam);
        return staTeams.stream()
                .peek(sta -> {
                    if (sta.getTeamLogoPath() != null && !sta.getTeamLogoPath().isEmpty()) {
                        sta.setTeamLogoPath(server + sta.getTeamLogoPath());
                    }
                    if (sta.getTeamPhotoPath() != null && !sta.getTeamPhotoPath().isEmpty()) {
                        sta.setTeamPhotoPath(server + sta.getTeamPhotoPath());
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * 根据联赛ID查询球队信息
     */
    @Override
    public List<StaTeam> selectStaTeamByLeagueId(Long leagueId) {
        List<StaTeam> staTeams = staTeamMapper.selectStaTeamByLeagueId(leagueId);
        return staTeams.stream()
                .peek(sta -> {
                    if (sta.getTeamLogoPath() != null && !sta.getTeamLogoPath().isEmpty()) {
                        sta.setTeamLogoPath(server + sta.getTeamLogoPath());
                    }
                    if (sta.getTeamPhotoPath() != null && !sta.getTeamPhotoPath().isEmpty()) {
                        sta.setTeamPhotoPath(server + sta.getTeamPhotoPath());
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * 新增球队信息
     * 
     * @param staTeam 球队信息
     * @return 结果
     */
    @Override
    public Long insertStaTeam(StaTeam staTeam) throws IOException {
        staTeam.setCreateTime(DateUtils.getNowDate());
        MultipartFile teamLogo = staTeam.getTeamLogo();
        MultipartFile teamPhoto = staTeam.getTeamPhoto();
        try {
            if (teamLogo !=null && !teamLogo.isEmpty())
            {
                //上传logo
                String teamLogoPath = FileUploadUtils.upload(uploadImgPath, teamLogo);
                staTeam.setTeamLogoPath(teamLogoPath);
            }
            if (teamPhoto !=null && !teamPhoto.isEmpty())
            {
                //上传球队照片
                String teamPhotoPath = FileUploadUtils.upload(uploadImgPath, teamPhoto);
                staTeam.setTeamPhotoPath(teamPhotoPath);
            }
            staTeamMapper.insertStaTeam(staTeam);
            //默认添加一个“其他”球员
            StaPlayer staPlayer = new StaPlayer();
            staPlayer.setTeamId(staTeam.getId());
            staPlayer.setJerseyNumber(100);
            staPlayer.setName("其他");
            staPlayerMapper.insertStaPlayer(staPlayer);
            return staTeam.getId();
        }
        catch (Exception e)
        {
            throw new IOException(e.getMessage(), e);
        }
    }

    /**
     * 修改球队信息
     * 
     * @param staTeam 球队信息
     * @return 结果
     */
    @Override
    public int updateStaTeam(StaTeam staTeam) throws IOException {
        staTeam.setUpdateTime(DateUtils.getNowDate());
        if (staTeam.getIdStr() != null && !staTeam.getIdStr().isEmpty() && !"null".equals(staTeam.getIdStr())) {
            try {
                String idStr = staTeam.getIdStr();
                Long i = Long.valueOf(idStr);
                staTeam.setId(i);
            } catch (NumberFormatException e) {
                // 处理无效的ID格式，不设置ID
            }
        }
        MultipartFile teamLogo = staTeam.getTeamLogo();
        if (teamLogo != null){
            //上传logo
            String logoPath = FileUploadUtils.upload(uploadImgPath, teamLogo);
            staTeam.setTeamLogoPath(logoPath);
        }
        MultipartFile teamPhoto = staTeam.getTeamPhoto();
        if (teamPhoto !=null && !teamPhoto.isEmpty())
            {
                //上传球队照片
                String teamPhotoPath = FileUploadUtils.upload(uploadImgPath, teamPhoto);
                staTeam.setTeamPhotoPath(teamPhotoPath);
            }

        // 先查询原球队信息，判断名称是否变更
        StaTeam oldTeam = staTeamMapper.selectStaTeamById(staTeam.getId());
        int rows = staTeamMapper.updateStaTeam(staTeam);

        // 球队名称变更时，同步更新赛程表中的主客队名称
        if (rows > 0 && staTeam.getTeamTitle() != null && oldTeam != null
                && !staTeam.getTeamTitle().equals(oldTeam.getTeamTitle())) {
            staGameMapper.updateTeamNameInGame(staTeam.getId(), staTeam.getTeamTitle());
        }

        return rows;
    }

    /**
     * 批量删除球队信息
     * 
     * @param ids 需要删除的球队信息主键
     * @return 结果
     */
    @Override
    public int deleteStaTeamByIds(Long[] ids)
    {
        return staTeamMapper.deleteStaTeamByIds(ids);
    }

    /**
     * 删除球队信息信息
     * 
     * @param id 球队信息主键
     * @return 结果
     */
    @Override
    public int deleteStaTeamById(Long id)
    {
        return staTeamMapper.deleteStaTeamById(id);
    }

    /**
     * 按组别查询球队分组列表
     * 
     * 实现逻辑：
     * 1. 查询符合条件的球队列表（按联赛ID和组别筛选）
     * 2. 按groupType分组（1-邀请组，2-公开组）
     * 3. 构建分组结果VO返回
     * 
     * @param leagueId 联赛ID（可选，为null时查全部）
     * @param groupType 组别：0-全部，1-邀请组，2-公开组
     * @return 分组结果
     */
    @Override
    public TeamGroupResultVO selectTeamGroups(Long leagueId, Integer groupType) {
        // 构建查询条件
        StaTeam query = new StaTeam();
        if (leagueId != null) {
            query.setLeagueId(leagueId);
        }
        // groupType=0或null时查全部，不设条件
        if (groupType != null && groupType > 0) {
            query.setGroupType(groupType);
        }

        // 一次SQL查询所有符合条件的球队
        List<StaTeam> teams = staTeamMapper.selectStaTeamList(query);

        // 按groupType分组，key=组别，value=球队列表
        Map<Integer, List<StaTeam>> groupedTeams = teams.stream()
                .filter(t -> t.getGroupType() != null)
                .collect(Collectors.groupingBy(StaTeam::getGroupType, LinkedHashMap::new, Collectors.toList()));

        // 构建分组VO列表
        List<TeamGroupVO> groupVOs = new ArrayList<>();
        int totalTeams = 0;
        // 限制人数：取联赛信息的 maxTeamPlayers，放到每支球队上
        Integer capacity = selectLeagueCapacity(leagueId);

        for (Map.Entry<Integer, List<StaTeam>> entry : groupedTeams.entrySet()) {
            TeamGroupVO groupVO = new TeamGroupVO();
            groupVO.setGroupType(entry.getKey());
            // 组别名称：1-邀请组，2-公开组，其他-其他
            groupVO.setGroupName(convertGroupTypeName(entry.getKey()));

            // 转换球队列表为简要信息VO
            List<TeamBriefVO> briefTeams = entry.getValue().stream()
                    .map(t -> convertToBriefVO(t, capacity))
                    .collect(Collectors.toList());

            groupVO.setTeams(briefTeams);
            groupVO.setTotalCount(briefTeams.size());
            groupVOs.add(groupVO);
            totalTeams += briefTeams.size();
        }

        // 构建最终结果
        TeamGroupResultVO result = new TeamGroupResultVO();
        result.setGroups(groupVOs);
        result.setTotalGroups(groupVOs.size());
        result.setTotalTeams(totalTeams);

        return result;
    }

    /**
     * 组别数字转中文名称
     * 1-邀请组，2-公开组
     */
    private String convertGroupTypeName(Integer groupType) {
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
            default: return "其他";
        }
    }

    /**
     * 将StaTeam转换为简要信息VO
     * 拼接Logo完整URL，设置idStr兼容前端
     */
    private TeamBriefVO convertToBriefVO(StaTeam team, Integer capacity) {
        TeamBriefVO vo = new TeamBriefVO();
        vo.setId(team.getId());
        vo.setTeamTitle(team.getTeamTitle());

        // 拼接Logo完整URL
        String logoPath = team.getTeamLogoPath();
        vo.setTeamLogoPath(logoPath != null && !logoPath.isEmpty() ? server + logoPath : null);

        vo.setHomeColor(team.getHomeColor());
        vo.setAwayColor(team.getAwayColor());
        vo.setMemberCount(team.getMemberCount());
        vo.setGameOrderCount(team.getGameOrderCount());
        vo.setCity(team.getCity());
        vo.setVerifyCode(team.getVerifyCode());
        vo.setCapacity(capacity);
        return vo;
    }

    /**
     * 查询联赛信息中的人数限制（未传联赛或联赛不存在时返回 null）
     */
    private Integer selectLeagueCapacity(Long leagueId) {
        if (leagueId == null) {
            return null;
        }
        StaLeagueMatch league = staLeagueMatchMapper.selectStaLeagueMatchById(leagueId);
        return league == null ? null : league.getMaxTeamPlayers();
    }
}
