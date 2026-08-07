package com.ruoyi.project.group.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 分组表格数据DTO
 * 用于返回分组的表格形式数据，包含表头和行数据
 */
@Data
public class GroupTableDTO {
    
    /** 分组ID */
    private Long id;
    
    /** 分组名称，如 "A组" */
    private String groupName;
    
    /** 表头数组，第一个元素是分组标题，后面是球队名称，最后是统计项 */
    private List<String> headers;
    
    /** 行数据列表，每行代表一个球队 */
    private List<TeamRowDTO> rows;
}
