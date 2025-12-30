package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJob分页查询参数实体.
 */
@Data
public class XxlJobPageListQuery {

    /**
     * 起始索引 默认0.
     */
    private int start = 0;

    /**
     * 每页条数 默认10.
     */
    private int length = 10;
}
