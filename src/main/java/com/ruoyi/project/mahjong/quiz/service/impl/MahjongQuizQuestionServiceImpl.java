package com.ruoyi.project.mahjong.quiz.service.impl;

import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizAttempt;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizFavorite;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizQuestion;
import com.ruoyi.project.mahjong.quiz.domain.vo.*;
import com.ruoyi.project.mahjong.quiz.mapper.MahjongQuizAttemptMapper;
import com.ruoyi.project.mahjong.quiz.mapper.MahjongQuizFavoriteMapper;
import com.ruoyi.project.mahjong.quiz.mapper.MahjongQuizQuestionMapper;
import com.ruoyi.project.mahjong.quiz.service.IMahjongQuizQuestionService;
import com.ruoyi.project.mahjong.tile.domain.MahjongTileDict;
import com.ruoyi.project.mahjong.tile.mapper.MahjongTileDictMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 麻将题目 Service 实现
 * 查询时自动关联 tile_dict 补齐瓦片 imageUrl，
 * 新增/更新/删除直接操作题目表
 */
@Service
public class MahjongQuizQuestionServiceImpl implements IMahjongQuizQuestionService {

    @Autowired
    private MahjongQuizQuestionMapper questionMapper;

    @Autowired
    private MahjongTileDictMapper tileDictMapper;

    @Autowired
    private MahjongQuizAttemptMapper attemptMapper;

    @Autowired
    private MahjongQuizFavoriteMapper favoriteMapper;

    @Override
    public List<QuizQuestionVO> listWithTileImage(MahjongQuizQuestion query) {
        List<MahjongQuizQuestion> questions = questionMapper.selectList(query);
        // 一次批量查出所有用到的 tile code → imageUrl 映射，避免 N+1 查询
        Map<String, String> codeImageMap = buildCodeImageMap(questions);
        // 批量查当前用户已收藏的题目ID集合，避免逐条查询
        Set<Long> favoriteIds = selectFavoriteIdSet(questions);
        return questions.stream()
                .map(q -> {
                    QuizQuestionVO vo = toVO(q, codeImageMap);
                    vo.setIsFavorite(favoriteIds.contains(q.getId()) ? 1 : 0);
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public QuizQuestionVO getByIdWithTileImage(Long id) {
        MahjongQuizQuestion q = questionMapper.selectById(id);
        if (q == null) {
            return null;
        }
        Map<String, String> codeImageMap = buildCodeImageMap(q);
        QuizQuestionVO vo = toVO(q, codeImageMap);
        vo.setIsFavorite(isFavorite(id) ? 1 : 0);
        return vo;
    }

    @Override
    public boolean save(MahjongQuizQuestion entity) {
        Date now = new Date();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        if (entity.getStatus() == null) {
            entity.setStatus(0);
        }
        // 难度默认初级（1）
        if (entity.getDifficulty() == null) {
            entity.setDifficulty(1);
        }
        // 题目类型默认红中拆搭（1）
        if (entity.getQuizType() == null) {
            entity.setQuizType(1);
        }
        // 唯一性校验：同一副手牌（保持原有牌序）只能出现一次
        if (entity.getHandTiles() != null && !entity.getHandTiles().isEmpty()) {
            if (questionMapper.countByHandTiles(toTilesJson(entity.getHandTiles())) > 0) {
                throw new RuntimeException("该手牌组合已存在，请勿重复添加");
            }
        }
        // 自动排序：前端没传 questionIndex 时，取当前最大值 +1
        // （数据库 MAX 为 null 时说明表空，默认从 1 开始）
        if (entity.getQuestionIndex() == null) {
            Integer max = questionMapper.selectMaxQuestionIndex();
            entity.setQuestionIndex((max == null ? 0 : max) + 1);
        }
        return questionMapper.insert(entity) > 0;
    }

    @Override
    public boolean updateById(MahjongQuizQuestion entity) {
        // 更新前校验：handTiles 与数据库原记录相同则拒绝（提示前端无变化）
        if (entity.getId() != null && entity.getHandTiles() != null && !entity.getHandTiles().isEmpty()) {
            MahjongQuizQuestion old = questionMapper.selectById(entity.getId());
            if (old != null && old.getHandTiles() != null
                    && toTilesJson(old.getHandTiles()).equals(toTilesJson(entity.getHandTiles()))) {
                throw new RuntimeException("手牌内容未变化，无需更新");
            }
        }
        entity.setUpdateTime(new Date());
        return questionMapper.updateById(entity) > 0;
    }

    @Override
    public boolean removeById(Long id) {
        return questionMapper.deleteById(id) > 0;
    }

    @Override
    public List<Map<String, Object>> selectAllIdIndex() {
        // 登录可选：有 token 就联查答题/收藏状态，没 token 传 null，SQL 自然查不到任何答题记录
        return questionMapper.selectAllIdIndex(tryGetUserId());
    }

    @Override
    @Transactional
    public boolean submitAnswer(Long questionId, String userSelectedAnswer) {
        Long userId = requireUserId();  // 写操作必须登录
        MahjongQuizQuestion q = questionMapper.selectById(questionId);
        if (q == null) {
            throw new RuntimeException("题目不存在");
        }
        // 判题（忽略大小写，防止前端传小写 key）
        boolean correct = q.getCorrectAnswer() != null
                && q.getCorrectAnswer().equalsIgnoreCase(userSelectedAnswer);

        // 落库答题记录，供选关列表展示答对/答错状态
        MahjongQuizAttempt attempt = new MahjongQuizAttempt();
        attempt.setUserId(userId);
        attempt.setQuestionId(questionId);
        attempt.setUserAnswer(userSelectedAnswer);
        attempt.setIsCorrect(correct ? 1 : 0);
        attempt.setAnswerTime(new Date());
        attemptMapper.insert(attempt);

        // 仅返回判题结果，不再返回完整题目信息（前端另行查询）
        return correct;
    }

    @Override
    @Transactional
    public boolean toggleFavorite(Long questionId) {
        Long userId = requireUserId();  // 写操作必须登录
        // 已收藏则取消，未收藏则新增
        if (favoriteMapper.countByUserAndQuestion(userId, questionId) > 0) {
            favoriteMapper.deleteByUserAndQuestion(userId, questionId);
            return false;
        }
        MahjongQuizFavorite favorite = new MahjongQuizFavorite();
        favorite.setUserId(userId);
        favorite.setQuestionId(questionId);
        favorite.setCreateTime(new Date());
        favoriteMapper.insert(favorite);
        return true;
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 从题目中收集所有 tile code，批量查询 tile_dict，构建 code→imageUrl 映射
     */
    private Map<String, String> buildCodeImageMap(List<MahjongQuizQuestion> questions) {
        Set<String> codes = new HashSet<>();
        for (MahjongQuizQuestion q : questions) {
            collectCodes(q, codes);
        }
        return queryImageMap(codes);
    }

    /** 单题版本 */
    private Map<String, String> buildCodeImageMap(MahjongQuizQuestion q) {
        Set<String> codes = new HashSet<>();
        collectCodes(q, codes);
        return queryImageMap(codes);
    }

    /** 从题目各字段中收集 tile code */
    private void collectCodes(MahjongQuizQuestion q, Set<String> codes) {
        if (q.getHandTiles() != null) {
            codes.addAll(q.getHandTiles());
        }
        if (q.getOptionList() != null) {
            for (Map<String, Object> opt : q.getOptionList()) {
                Object tileCode = opt.get("tileCode");
                if (tileCode != null) {
                    codes.add(tileCode.toString());
                }
            }
        }
        if (q.getAnalysisTileCode() != null) {
            codes.add(q.getAnalysisTileCode());
        }
    }

    /** 批量查询 tile_dict，构建 code→imageUrl */
    private Map<String, String> queryImageMap(Set<String> codes) {
        if (codes.isEmpty()) {
            return Collections.emptyMap();
        }
        List<MahjongTileDict> dicts = tileDictMapper.selectByCodes(new ArrayList<>(codes));
        return dicts.stream().collect(Collectors.toMap(
                MahjongTileDict::getCode,
                MahjongTileDict::getImageUrl,
                (a, b) -> a   // code 唯一，冲突时取前者
        ));
    }

    /** 实体 → VO，补齐 imageUrl（解析字段扁平化 + 正确牌直接返回图片 URL） */
    private QuizQuestionVO toVO(MahjongQuizQuestion q, Map<String, String> codeImageMap) {
        QuizQuestionVO vo = new QuizQuestionVO();
        vo.setId(q.getId());
        vo.setQuestionIndex(q.getQuestionIndex());
        vo.setTitle(q.getTitle());
        vo.setDifficulty(q.getDifficulty());
        vo.setQuizType(q.getQuizType());
        vo.setCorrectAnswer(q.getCorrectAnswer());

        // 手牌：code → TileVO(code, imageUrl)
        if (q.getHandTiles() != null) {
            vo.setHandTiles(q.getHandTiles().stream()
                    .map(code -> new TileVO(code, codeImageMap.getOrDefault(code, "")))
                    .collect(Collectors.toList()));
        }

        // 选项：每个选项含 key 和 tile{code, imageUrl}
        if (q.getOptionList() != null) {
            vo.setOptions(q.getOptionList().stream().map(opt -> {
                OptionVO optionVO = new OptionVO();
                optionVO.setKey((String) opt.get("key"));
                String tileCode = (String) opt.get("tileCode");
                optionVO.setTile(new TileVO(tileCode, codeImageMap.getOrDefault(tileCode, "")));
                return optionVO;
            }).collect(Collectors.toList()));
        }

        // 解析（扁平化：correctTileCode 直接返回图片 URL）
        vo.setAnalysisTileCode(q.getAnalysisTileCode());
        vo.setAnalysisTileImageUrl(codeImageMap.getOrDefault(q.getAnalysisTileCode(), ""));
        vo.setAnalysisText(q.getAnalysisText());

        return vo;
    }

    /** 手牌按原牌序转 JSON 数组串，用于唯一性查询 */
    private String toTilesJson(List<String> tiles) {
        return "[\"" + String.join("\",\"", tiles) + "\"]";
    }

    /**
     * 尝试获取当前登录用户ID（登录可选）
     * 未登录时返回 null，SQL 里联查 userId=null 自然查不到答题/收藏记录
     */
    private Long tryGetUserId() {
        try {
            return SecurityUtils.getUserId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前登录用户ID（必须登录）
     * 未登录时抛 401，写操作接口统一用这个
     */
    private Long requireUserId() {
        return SecurityUtils.getUserId();
    }

    /**
     * 判断当前用户是否已收藏某题（未登录返回 false）
     */
    private boolean isFavorite(Long questionId) {
        Long userId = tryGetUserId();
        return userId != null && favoriteMapper.countByUserAndQuestion(userId, questionId) > 0;
    }

    /**
     * 批量查询当前用户在指定题目列表中已收藏的 questionId 集合（未登录返回空集合）
     */
    private Set<Long> selectFavoriteIdSet(List<MahjongQuizQuestion> questions) {
        Long userId = tryGetUserId();
        if (userId == null || questions.isEmpty()) {
            return Collections.emptySet();
        }
        List<Long> ids = questions.stream().map(MahjongQuizQuestion::getId).collect(Collectors.toList());
        return new HashSet<>(favoriteMapper.selectFavoriteQuestionIds(userId, ids));
    }
}
