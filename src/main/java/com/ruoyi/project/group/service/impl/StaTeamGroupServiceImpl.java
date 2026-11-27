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
            
            // 1. 按积分降序排序（积分越高排名越靠前）
            rows.sort((a, b) -> Integer.compare(b.getIntegral(), a.getIntegral()));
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
     * 净胜分计算规则：
     * 1. 组内相互比赛尚未全部结束：所有比赛正常计入净胜分
     * 2. 组内相互比赛全部结束：排除与"全败球队(胜场=0)"和"全胜球队(胜场=已打场数)"的比赛
     *
     * 胜负、积分始终包含所有已打比赛；排序按积分降序，同积分按净胜分降序
     */
    private List<TeamRowDTO> calculateStatsAndSort(List<TeamRowDTO> rows,
                                                   List<Long> teamIds,
                                                   Map<String, String> scoreMap) {
        // ===== 1. 统计每支球队在组内的胜场、负场、已打场数 =====
        Map<Long, Integer> winMap = new HashMap<>();
        Map<Long, Integer> lossMap = new HashMap<>();
        Map<Long, Integer> playedMap = new HashMap<>();
        for (TeamRowDTO row : rows) {
            int wins = 0, losses = 0, played = 0;
            for (Long opponentId : teamIds) {
                if (opponentId.equals(row.getTeamId())) {
                    continue;
                }
                String scoreStr = getScoreBetween(row.getTeamId(), opponentId, scoreMap, row.getTeamId());
                if (scoreStr.equals("-")) {
                    continue;
                }
                String[] parts = scoreStr.split(":");
                int myScore = Integer.parseInt(parts[0]);
                int opponentScore = Integer.parseInt(parts[1]);
                played++;
                if (myScore > opponentScore) {
                    wins++;
                } else if (myScore < opponentScore) {
                    losses++;
                }
            }
            winMap.put(row.getTeamId(), wins);
            lossMap.put(row.getTeamId(), losses);
            playedMap.put(row.getTeamId(), played);
        }

        // ===== 2. 判断组内相互比赛是否全部结束 =====
        boolean groupCompleted = isGroupCompleted(teamIds, scoreMap);

        // ===== 3. 仅在全部结束时，识别需排除的对手（全败/全胜）=====
        Set<Long> excludedOpponentIds = new HashSet<>();
        if (groupCompleted) {
            for (Long teamId : teamIds) {
                int played = playedMap.getOrDefault(teamId, 0);
                int wins = winMap.getOrDefault(teamId, 0);
                // 已打比赛且全败 或 已打比赛且全胜：排除
                if (played > 0 && (wins == 0 || wins == played)) {
                    excludedOpponentIds.add(teamId);
                }
            }
        }

        // ===== 4. 计算净胜分（按规则决定是否排除对手）、胜负、积分 =====
        for (TeamRowDTO row : rows) {
            int wins = winMap.getOrDefault(row.getTeamId(), 0);
            int losses = lossMap.getOrDefault(row.getTeamId(), 0);
            int totalScore = 0;
            int totalConceded = 0;

            for (Long opponentId : teamIds) {
                if (opponentId.equals(row.getTeamId())) {
                    continue;
                }
                String scoreStr = getScoreBetween(row.getTeamId(), opponentId, scoreMap, row.getTeamId());
                if (scoreStr.equals("-")) {
                    continue;
                }
                String[] parts = scoreStr.split(":");
                int myScore = Integer.parseInt(parts[0]);
                int opponentScore = Integer.parseInt(parts[1]);

                // 净胜分：仅在组内全部结束时排除全败/全胜对手；否则全部计入
                if (!excludedOpponentIds.contains(opponentId)) {
                    totalScore += myScore;
                    totalConceded += opponentScore;
                }
            }

            row.setWinloss(wins + "/" + losses);
            row.setGoal(totalScore - totalConceded);
            // 积分：胜2分，负1分，弃权0分
            row.setIntegral(wins * 2 + losses * 1);
        }

        // ===== 5. 排序：积分降序，同积分按净胜分降序 =====
        rows.sort(Comparator
                .comparing(TeamRowDTO::getIntegral, Comparator.nullsLast(Integer::compareTo)).reversed()
                .thenComparing(TeamRowDTO::getGoal, Comparator.nullsLast(Integer::compareTo)).reversed());
        return rows;
    }

    /**
     * 判断组内相互比赛是否全部结束
     * 组内任意两支球队之间都已有比分记录，则视为全部结束
     */
    private boolean isGroupCompleted(List<Long> teamIds, Map<String, String> scoreMap) {
        for (int i = 0; i < teamIds.size(); i++) {
            for (int j = i + 1; j < teamIds.size(); j++) {
                if (!scoreMap.containsKey(buildKey(teamIds.get(i), teamIds.get(j)))) {
                    return false;
                }
            }
        }
        return true;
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
