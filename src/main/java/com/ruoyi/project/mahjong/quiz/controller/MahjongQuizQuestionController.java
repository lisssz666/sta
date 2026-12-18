package com.ruoyi.project.mahjong.quiz.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.controller.BaseController;
import com.ruoyi.framework.web.domain.AjaxResult;
import com.ruoyi.framework.web.page.TableDataInfo;
import com.ruoyi.project.game.organize.util.RequestParamParser;
import com.ruoyi.project.mahjong.quiz.domain.MahjongQuizQuestion;
import com.ruoyi.project.mahjong.quiz.domain.vo.QuizQuestionVO;
import com.ruoyi.project.mahjong.quiz.service.IMahjongQuizQuestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 麻将题目 Controller
 *
 * 所有写接口（add / updateById / submitAnswer）参照 StaOrganizeGameController：
 * 使用 RequestParamParser 统一解析 JSON body / form-data / query 参数，
 * 再用 Jackson ObjectMapper 转成实体，不再手写 request.getParameter 解析。
 *
 * JSON 字段（handTiles / options）同时兼容三种格式：
 *   ① 合法 JSON     ["1m","2m"]            /  [{"key":"A",...}]
 *   ② JS 字面量     [1m, 2m]               /  [{key: A, tileCode: 3m}]
 *   ③ 逗号分割      1m,2m,3m               /  ——
 */
@RestController
@RequestMapping("/mahjong/quiz/question")
public class MahjongQuizQuestionController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(MahjongQuizQuestionController.class);

    /** JS 对象字面量 key:value 匹配（key 无引号、value 无引号或单引号） */
    private static final Pattern JS_KV = Pattern.compile(
            "(\\w+)\\s*:\\s*(?:'([^']*)'|\"([^\"]*)\"|([^,}\\]]+))"
    );

    @Autowired
    private IMahjongQuizQuestionService service;

    @Autowired
    private ObjectMapper objectMapper;

    /** 万能参数解析器：统一处理 JSON body / form-data / query */
    private RequestParamParser requestParamParser;

    @Autowired
    public void init() {
        this.requestParamParser = new RequestParamParser(objectMapper);
    }

    // ==================== 只读接口 ====================

    /** 查询题目列表：支持 pageNum/pageSize 分页、quizType 题目类型切换（已补齐瓦片 imageUrl） */
    @GetMapping("/list")
    public TableDataInfo list(MahjongQuizQuestion query) {
        startPage();
        return getDataTable(service.listWithTileImage(query));
    }

    /** 根据ID查询题目详情 */
    @GetMapping("/getById")
    public AjaxResult getById(Long id) {
        if (id == null) return AjaxResult.error("ID不能为空");
        QuizQuestionVO vo = service.getByIdWithTileImage(id);
        if (vo == null) return AjaxResult.error("题目不存在");
        return AjaxResult.success(vo);
    }

    /** 选关列表：支持 pageNum/pageSize 分页、quizType 题目类型切换，按题号升序 */
    @GetMapping("/allIdIndex")
    public TableDataInfo allIdIndex(Integer quizType) {
        startPage();
        return getDataTable(service.selectAllIdIndex(quizType));
    }

    // ==================== 写接口 ====================

    /**
     * 新增题目（JSON body / form-data / query 三种入参方式通用）
     * 字段名兼容：optionList → options（Flutter dio 对 options 字段名处理有问题）
     */
    @PostMapping("/add")
    public AjaxResult add(@RequestBody(required = false) Map<String, Object> jsonBody,
                          @RequestParam(required = false) Map<String, String> queryParams,
                          @RequestHeader(required = false) String contentType,
                          HttpServletRequest request) {
        try {
            log.info("答题请求数据request: {}", request.getParameterMap());
            log.info("答题请求数据queryParams: {}", queryParams);
            Map<String, Object> data = requestParamParser.parseRequestParams(
                    jsonBody, queryParams, contentType, request);
                    log.info("新增题目请求数据: {}", data);
            if (data.isEmpty()) return AjaxResult.error("请求数据不能为空");
            MahjongQuizQuestion entity = toEntity(data, request);
            log.info("新增题目: questionIndex={}, title={}, handTiles.size={}, optionList.size={}",
                    entity.getQuestionIndex(), entity.getTitle(),
                    safeSize(entity.getHandTiles()), safeSize(entity.getOptionList()));
            if (!service.save(entity)) {
                return AjaxResult.error();
            }
            // 返回新增后的完整题目（含瓦片 imageUrl）
            return AjaxResult.success(service.getByIdWithTileImage(entity.getId()));
        } catch (RuntimeException e) {
            // 业务校验异常（如手牌重复）直接返回提示，不打印堆栈
            log.warn("新增题目失败: {}", e.getMessage());
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            log.error("新增题目失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /** 更新题目（入参方式同 add） */
    @PutMapping("/updateById")
    public AjaxResult update(@RequestBody(required = false) Map<String, Object> jsonBody,
                             @RequestParam(required = false) Map<String, String> queryParams,
                             @RequestHeader(required = false) String contentType,
                             HttpServletRequest request) {
        try {
            log.info("答题请求数据request: {}", request.getParameterMap());
            log.info("答题请求数据queryParams: {}", queryParams);
            Map<String, Object> data = requestParamParser.parseRequestParams(
                    jsonBody, queryParams, contentType, request);
            if (data.isEmpty() || !data.containsKey("id")) return AjaxResult.error("ID不能为空");
            MahjongQuizQuestion entity = toEntity(data, request);
            log.info("更新题目: id={}, handTiles={}", entity.getId(), entity.getHandTiles());
            if (!service.updateById(entity)) {
                return AjaxResult.error();
            }
            // 返回修改后的完整题目（含瓦片 imageUrl）
            return AjaxResult.success(service.getByIdWithTileImage(entity.getId()));
        } catch (Exception e) {
            log.error("更新题目失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /** 根据ID删除题目 */
    @DeleteMapping("/deleteById")
    public AjaxResult delete(Long id) {
        if (id == null) return AjaxResult.error("ID不能为空");
        return toAjax(service.removeById(id));
    }

    /** 答题接口：判题 + 落库答题记录，返回题目详情和 isCorrect 判题结果 */
    @PostMapping("/submitAnswer")
    public AjaxResult submitAnswer(@RequestBody(required = false) Map<String, Object> jsonBody,
                                   @RequestParam(required = false) Map<String, String> queryParams,
                                   @RequestHeader(required = false) String contentType,
                                   HttpServletRequest request) {
        try {
            Map<String, Object> data = requestParamParser.parseRequestParams(
                    jsonBody, queryParams, contentType, request);
            Long questionId = toLong(data.get("questionId"));
            String answer = (String) data.get("userSelectedAnswer");
            if (questionId == null) return AjaxResult.error("题目ID不能为空");
            if (answer == null || answer.isEmpty()) return AjaxResult.error("用户答案不能为空");
            return AjaxResult.success(service.submitAnswer(questionId, answer));
        } catch (ServiceException e) {
            throw e;  // 透传给全局异常处理器（带 code=401 等）
        } catch (RuntimeException e) {
            log.warn("答题失败: {}", e.getMessage());
            return AjaxResult.error(e.getMessage());
        } catch (Exception e) {
            log.error("答题失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    /** 收藏/取消收藏切换，data 返回切换后的状态：true-已收藏，false-未收藏 */
    @PostMapping("/toggleFavorite")
    public AjaxResult toggleFavorite(HttpServletRequest request) {
        try {
            // 先取 query / form 参数，取不到再读 JSON body，三种提交方式都能兼容
            Long questionId = toLong(request.getParameter("questionId"));
            if (questionId == null) {
                Map<String, Object> data = requestParamParser.parseRequestParams(null, null, null, request);
                questionId = toLong(data.get("questionId"));
            }
            if (questionId == null) return AjaxResult.error("题目ID不能为空");
            return AjaxResult.success(service.toggleFavorite(questionId));
        } catch (ServiceException e) {
            throw e;  // 透传给全局异常处理器（未登录返回 401）
        } catch (Exception e) {
            log.error("收藏操作失败", e);
            return AjaxResult.error("操作失败: " + e.getMessage());
        }
    }

    // ==================== Map → Entity 转换 ====================
    // 核心问题：dio 对 List 同名字段重复提交（handTiles=3m&handTiles=5m...），
    // RequestParamParser 只保留第一个值；且 Jackson 无法把 String "3m" 转 List，
    // 所以必须先摘除 JSON 字段、用 getParameterValues 取全量再手动解析。

    private MahjongQuizQuestion toEntity(Map<String, Object> data, HttpServletRequest request) {
        // 摘除 JSON 字段，防止 convertValue 把 String 强转 List 时崩溃
        Object handTilesRaw = data.remove("handTiles");
        Object optionListRaw = data.remove("optionList");
        if (optionListRaw == null) optionListRaw = data.remove("options");

        MahjongQuizQuestion entity = objectMapper.convertValue(data, MahjongQuizQuestion.class);

        // handTiles：多值参数优先 → 单值降级（JSON / JS字面量 / 逗号分割）
        entity.setHandTiles(parseStringList(handTilesRaw, request.getParameterValues("handTiles")));

        // optionList：同上，字段名 optionList（兼容旧 options）
        String[] optionValues = firstNonNull(request.getParameterValues("optionList"),
                                              request.getParameterValues("options"));
        entity.setOptionList(parseOptionList(optionListRaw, optionValues));

        return entity;
    }

    /**
     * 解析 handTiles → List<String>
     * 格式兼容：① 多值参数 ② 合法 JSON ③ JS 数组字面量 ④ 逗号分割
     */
    private List<String> parseStringList(Object raw, String[] multiValues) {
        if (multiValues != null && multiValues.length > 1) {
            return new ArrayList<>(Arrays.asList(multiValues));
        }
        if (raw == null) return new ArrayList<>();
        if (raw instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object o : (List<?>) raw) if (o != null) list.add(o.toString().trim());
            return list;
        }
        String s = raw.toString().trim();
        if (s.isEmpty()) return new ArrayList<>();
        // 尝试合法 JSON
        if (s.startsWith("[")) {
            try {
                return objectMapper.readValue(s,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            } catch (Exception ignored) {
                s = s.substring(1, s.endsWith("]") ? s.length() - 1 : s.length());
            }
        }
        return splitComma(s);
    }

    /**
     * 解析 optionList → List<Map<String, Object>>
     * 格式兼容：① 多值参数（逐个解析合并） ② 合法 JSON ③ JS 对象字面量
     */
    private List<Map<String, Object>> parseOptionList(Object raw, String[] multiValues) {
        if (multiValues != null && multiValues.length > 1) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (String v : multiValues) result.addAll(parseOptionsRaw(v));
            return result;
        }
        return parseOptionsRaw(raw);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseOptionsRaw(Object raw) {
        if (raw == null) return new ArrayList<>();
        if (raw instanceof List) return (List<Map<String, Object>>) raw;
        String s = raw.toString().trim();
        if (s.isEmpty() || !s.startsWith("[")) return new ArrayList<>();
        // 尝试合法 JSON → JS 对象字面量补引号后再 parse
        try {
            return objectMapper.readValue(s,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
        } catch (Exception ignored) { }
        try {
            return objectMapper.readValue(jsLiteralToJson(s),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
        } catch (Exception e) {
            log.warn("options 解析失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    // JS 对象字面量 → 合法 JSON：key/value 补双引号
    private String jsLiteralToJson(String js) {
        Matcher m = JS_KV.matcher(js);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String key = m.group(1);
            String val = m.group(2) != null ? m.group(2)
                    : m.group(3) != null ? m.group(3)
                    : m.group(4) != null ? m.group(4).trim() : "";
            String jsonVal = "true".equals(val) || "false".equals(val) || "null".equals(val)
                    || val.matches("-?\\d+(\\.\\d+)?") ? val : "\"" + val + "\"";
            m.appendReplacement(sb, "\"" + key + "\":" + jsonVal);
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ==================== 小工具 ====================

    /** 取第一个非 null 参数 */
    @SafeVarargs
    private final <T> T firstNonNull(T... args) {
        for (T t : args) if (t != null) return t;
        return null;
    }

    /** 逗号分割 → List<String> */
    private List<String> splitComma(String s) {
        List<String> result = new ArrayList<>();
        if (s == null || s.trim().isEmpty()) return result;
        for (String part : s.split(",")) {
            String t = part.trim();
            if (!t.isEmpty()) result.add(t);
        }
        return result;
    }

    /** 安全取 List 长度（null → 0） */
    private int safeSize(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /** Object → Long */
    private Long toLong(Object o) {
        if (o == null || o instanceof Long) return (Long) o;
        try { return Long.valueOf(o.toString()); } catch (NumberFormatException e) { return null; }
    }
}
