package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * XxlJobGroup分页查询参数实体.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class XxlJobGroupPageListQuery extends XxlJobPageListQuery {

    /**
     * 应用名称（模糊查询）.
     */
    private String appName;

    /**
     * 分组标题（模糊查询）.
     */
    private String title;
}
