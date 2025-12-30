package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * XxlJobGroup分页查询参数实体.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class XxlJobInfoPageListQuery extends XxlJobPageListQuery {

    /**
     * jobGroup 默认值1.
     */
    private int jobGroup = 1;

    /**
     * triggerStatus 默认值-1.
     */
    private int triggerStatus = -1;

    /**
     * jobDesc.
     */
    private String jobDesc;

    /**
     * executorHandler.
     */
    private String executorHandler;

    /**
     * author.
     */
    private String author;
}
