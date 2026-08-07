package com.ruoyi.project.group.service.impl;

import com.ruoyi.project.group.domain.StaTeamGroup;
import com.ruoyi.project.group.domain.TeamInfoDTO;
import com.ruoyi.project.group.domain.dto.AddTeamsRequest;
import com.ruoyi.project.group.domain.vo.GroupTableDTO;
import com.ruoyi.project.group.domain.vo.TeamRowDTO;
import com.ruoyi.project.group.mapper.StaTeamGroupMapper;
import com.ruoyi.project.group.service.StaTeamGroupService;
import com.ruoyi.project.game.domain.StaGame;
import com.ruoyi.project.game.mapper.StaGameMapper;
import com.ruoyi.project.team.domain.StaTeam;
import com.ruoyi.project.team.mapper.StaTeamMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 球队分组服务实现类
 * 
 * 提供球队分组的CRUD操作及分组列表查询（含球队统计信息和表格数据）
 */
@Service
public class StaTeamGroupServiceImpl implements StaTeamGroupService {

    @Autowired
    private StaTeamGroupMapper teamGroupMapper;

    @Autowired
    private StaTeamMapper staTeamMapper;

    @Autowired
    private StaGameMapper staGameMapper;

    /** 服务器地址，用于拼接图片完整URL */
    @Value("${spring.upload.server}")
    private String server;

    /** 统计项表头 */
    private static final String[] STAT_HEADERS = {"胜/负", "净胜分", "积分", "排名"};


    /**
     * 新建球队分组
     */
    @Override
    public int insertTeamGroup(StaTeamGroup teamGroup) {
        return teamGroupMapper.insertTeamGroup(teamGroup);
    }

    /**
     * 编辑球队分组
     */
    @Override
    public int updateTeamGroup(StaTeamGroup teamGroup) {
        return teamGroupMapper.updateTeamGroup(teamGroup);
    }

    /**
     * 删除球队分组
     */
    @Override
    public int deleteTeamGroup(Long id) {
        return teamGroupMapper.deleteTeamGroup(id);
    }

    /**
     * 根据联赛ID查询分组表格数据
     * 返回包含表头和行数据的表格结构，用于前端展示积分榜
     * 
     * @param leagueId 联赛ID
     * @return 分组表格数据列表
     * 
     * 执行流程：
     * 1. 查询联赛下所有分组
     * 2. 查询联赛所有已结束比赛，构建比分查找表
     * 3. 为每个分组构建表格数据（headers + rows）
     */
    @Override
    public List<GroupTableDTO> selectGroupTableByLeagueId(Long leagueId) {
        // 步骤1：查询联赛下所有分组信息
        List<StaTeamGroup> groups = teamGroupMapper.selectTeamGroupsByLeagueId(leagueId);
        
        // 步骤2：收集所有球队ID，批量查询球队信息
        Set<Long> allTeamIds = collectAllTeamIds(groups);
        Map<Long, StaTeam> teamMap = batchQueryTeams(allTeamIds);
        
        // 步骤3：查询联赛所有已结束比赛，构建比分查找表
        // key: "teamId1_teamId2" (小ID在前), value: "score1:score2"
        Map<String, String> scoreMap = buildScoreMap(leagueId);
        
        // 步骤4：为每个分组构建表格数据
        List<GroupTableDTO> result = new ArrayList<>();
        for (StaTeamGroup group : groups) {
            result.add(buildGroupTable(group, teamMap, scoreMap));
        }
        
        return result;
    }

    /**
     * 构建比分查找表
     * 
     * @param leagueId 联赛ID
     * @return 比分映射，key为 "小ID_大ID"，value为 "小ID的得分:大ID的得分"
     * 
     * 例如：球队A(1) vs 球队B(2)，A得55分，B得21分
     * key: "1_2", value: "55:21"
     */
    private Map<String, String> buildScoreMap(Long leagueId) {
        Map<String, String> scoreMap = new HashMap<>();
        
        // 查询联赛所有比赛
        StaGame query = new StaGame();
        query.setLeagueId(leagueId);
        List<StaGame> games = staGameMapper.selectStaGameList(query);
        
        // 遍历已结束比赛，记录比分
        for (StaGame game : games) {
            if (isGameFinished(game)) {
                Long homeId = game.getHomeid();
                Long awayId = game.getAwayid();
                int homeScore = game.getHteamScore() != null ? game.getHteamScore() : 0;
                int awayScore = game.getVteamScore() != null ? game.getVteamScore() : 0;
                
                // 构建key：小ID在前，大ID在后
                String key = buildKey(homeId, awayId);
                
                // 构建value：小ID的得分:大ID的得分
                long minId = Math.min(homeId, awayId);
                long maxId = Math.max(homeId, awayId);
                int minScore, maxScore;
                
                if (homeId == minId) {
                    minScore = homeScore;
                    maxScore = awayScore;
                } else {
                    minScore = awayScore;
                    maxScore = homeScore;
                }
                
                scoreMap.put(key, minScore + ":" + maxScore);
            }
        }
        
        return scoreMap;
    }

    /**
     * 构建比分查找的key
     * 
     * @param teamId1 球队ID1
     * @param teamId2 球队ID2
     * @return "小ID_大ID" 格式的key
     */
    private String buildKey(Long teamId1, Long teamId2) {
        long minId = Math.min(teamId1, teamId2);
        long maxId = Math.max(teamId1, teamId2);
        return minId + "_" + maxId;
    }

    /**
     * 获取两支球队之间的比分
     * 
     * @param teamId1 球队ID1
     * @param teamId2 球队ID2
     * @param scoreMap 比分查找表
     * @param currentId 当前球队ID（用于确定比分顺序）
     * @return 比分字符串，格式为 "当前球队得分:对手得分"，未比赛返回 "-"
     */
    private String getScoreBetween(Long teamId1, Long teamId2, Map<String, String> scoreMap, Long currentId) {
        String key = buildKey(teamId1, teamId2);
        String score = scoreMap.get(key);
        
        if (score == null) {
            return "-";
        }
        
        // 解析比分
        String[] parts = score.split(":");
        int minScore = Integer.parseInt(parts[0]);
        int maxScore = Integer.parseInt(parts[1]);
        
        // 确定当前球队是小ID还是大ID
        long minId = Math.min(teamId1, teamId2);
        long maxId = Math.max(teamId1, teamId2);
        
        // 如果当前球队是小ID，返回 "minScore:maxScore"
        // 如果当前球队是大ID，返回 "maxScore:minScore"
        if (currentId == minId) {
            return minScore + ":" + maxScore;
        } else {
            return maxScore + ":" + minScore;
        }
    }

    /**
     * 构建分组表格数据
     * 
     * @param group 分组实体
     * @param teamMap 球队ID到球队对象的映射
     * @param scoreMap 比分查找表
     * @return 分组表格DTO
     */
    private GroupTableDTO buildGroupTable(StaTeamGroup group, 
                                          Map<Long, StaTeam> teamMap, 
                                          Map<String, String> scoreMap) {
        // 构建表头（即使没有球队也返回分组表头）
        List<String> headers = new ArrayList<>();
        headers.add(group.getGroupName());
        
        // 解析球队ID列表
        List<Long> validTeamIds = new ArrayList<>();
        String teamIds = group.getTeamIds();
        if (teamIds != null && !teamIds.trim().isEmpty()) {
            // 过滤掉不存在的球队，把teamMap中的球队ID保留下来，其他球队ID过滤掉
            validTeamIds = Arrays.stream(teamIds.split(","))
                    .map(Long::valueOf)
                    .filter(teamMap::containsKey)
                    .collect(Collectors.toList());
        }
        
        List<TeamRowDTO> rows = new ArrayList<>();
        
        // 有球队时，构建完整表格
        if (!validTeamIds.isEmpty()) {
            // 添加球队名和统计项到表头
            for (Long teamId : validTeamIds) {
                headers.add(teamMap.get(teamId).getTeamTitle());
            }
            headers.addAll(Arrays.asList(STAT_HEADERS));
            
            // 构建行数据
            for (Long teamId : validTeamIds) {
                StaTeam team = teamMap.get(teamId);
                rows.add(buildTeamRow(team, validTeamIds, teamMap, scoreMap));
            }
            
            // 计算统计数据并排序
            rows = calculateStatsAndSort(rows, validTeamIds, scoreMap);
            
            // 设置排名
            int ranking = 1;
            for (TeamRowDTO row : rows) {
                row.setRanking(ranking++);
            }
        }
        
        // 构建返回对象
        GroupTableDTO table = new GroupTableDTO();
        table.setId(group.getId());
        table.setGroupName(group.getGroupName());
        table.setHeaders(headers);
        table.setRows(rows);
        
        return table;
    }

    /**
     * 构建单个球队的行数据
     * 
     * @param team 球队实体
     * @param allTeamIds 分组中所有球队ID列表
     * @param teamMap 球队映射
     * @param scoreMap 比分查找表
     * @return 球队行数据DTO
     */
    private TeamRowDTO buildTeamRow(StaTeam team, 
                                    List<Long> allTeamIds, 
                                    Map<Long, StaTeam> teamMap,
                                    Map<String, String> scoreMap) {
        TeamRowDTO row = new TeamRowDTO();
        row.setTeamId(team.getId());
        row.setTeamName(team.getTeamTitle());
        
        // 设置球队Logo（拼接服务器地址）
        String logoPath = team.getTeamLogoPath();
        row.setTeamLogo(logoPath != null && !logoPath.isEmpty() ? server + logoPath : null);
        
        // 构建比分数组
        List<String> scores = new ArrayList<>();
        // 遍历所有对手
        for (Long opponentId : allTeamIds) {
            if (opponentId.equals(team.getId())) {
                // 自己对阵自己，显示 "-"
                scores.add("-");
            } else {
                // 获取与对手的比分
                String score = getScoreBetween(team.getId(), opponentId, scoreMap, team.getId());
                scores.add(score);
            }
        }
        row.setScores(scores);
        
        return row;
    }

    /**
     * 计算统计数据并排序
     * 
     * @param rows 行数据列表
     * @param teamIds 球队ID列表
     * @param scoreMap 比分查找表
     * @return 排序后的行数据列表
     */
    private List<TeamRowDTO> calculateStatsAndSort(List<TeamRowDTO> rows, 
                                                    List<Long> teamIds, 
                                                    Map<String, String> scoreMap) {
        // 为每个球队计算统计数据
        for (TeamRowDTO row : rows) {
            int wins = 0;
            int losses = 0;
            int totalScore = 0;
            int totalConceded = 0;
            
            // 遍历该队与所有对手的比赛结果
            for (Long opponentId : teamIds) {
                if (opponentId.equals(row.getTeamId())) {
                    // 自己对阵自己，跳过
                    continue;
                }
                // 获取与对手的比分
                String scoreStr = getScoreBetween(row.getTeamId(), opponentId, scoreMap, row.getTeamId());
                if (!scoreStr.equals("-")) {
                    String[] parts = scoreStr.split(":");
                    int myScore = Integer.parseInt(parts[0]);
                    int opponentScore = Integer.parseInt(parts[1]);
                    // 累加得分
                    totalScore += myScore;
                    // 累加失分
                    totalConceded += opponentScore;
                    
                    if (myScore > opponentScore) {
                        wins++;
                    } else if (myScore < opponentScore) {
                        losses++;
                    }
                }
            }
            
            // 设置统计数据
            row.setWinloss(wins + "/" + losses);
            // 计算净胜分
            row.setGoal(totalScore - totalConceded);
            // 计算积分：胜2分，负1分，弃权0分
            int integral = wins * 2 + losses * 1;
            row.setIntegral(integral);
        }
        
        // 按积分降序排序，积分相同按净胜分降序
        rows.sort(Comparator
                .comparing(TeamRowDTO::getIntegral, Comparator.nullsLast(Integer::compareTo)).reversed()
                .thenComparing(TeamRowDTO::getGoal, Comparator.nullsLast(Integer::compareTo)).reversed());
        
        return rows;
    }

    // ==================== 以下为接口的辅助方法，保留兼容 ====================

    /**
     * 收集所有分组中的球队ID
     */
    private Set<Long> collectAllTeamIds(List<StaTeamGroup> groups) {
        return groups.stream()
                .map(StaTeamGroup::getTeamIds)
                .filter(Objects::nonNull)
                .filter(s -> !s.trim().isEmpty())
                .flatMap(ids -> Arrays.stream(ids.split(",")))
                .map(Long::valueOf)
                .collect(Collectors.toSet());
    }

    /**
     * 批量查询球队信息
     */
    private Map<Long, StaTeam> batchQueryTeams(Set<Long> teamIds) {
        if (teamIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> idList = new ArrayList<>(teamIds);
        List<StaTeam> teams = staTeamMapper.selectStaTeamByIds(idList);
        return teams.stream()
                .collect(Collectors.toMap(StaTeam::getId, t -> t));
    }

    /**
     * 判断比赛是否已结束
     */
    private boolean isGameFinished(StaGame game) {
        return game.getGameStatus() != null && game.getGameStatus() >= 13;
    }

    /**
     * 批量向分组中添加球队ID
     */
    @Override
    public int addTeamsToGroup(AddTeamsRequest request) {
        Long groupId = request.getGroupId();
        List<Long> teamIds = request.getTeamIds();
        String teamIdsStr = String.join(",", teamIds.stream().map(String::valueOf).collect(Collectors.toList()));
        return teamGroupMapper.addTeamsToGroup(groupId, teamIdsStr);
    }

    /**
     * 批量从分组中删除球队ID
     */
    @Override
    public int removeTeamsFromGroup(AddTeamsRequest request) {
        return teamGroupMapper.removeTeamsFromGroup(request.getGroupId(), request.getTeamId());
    }

}
