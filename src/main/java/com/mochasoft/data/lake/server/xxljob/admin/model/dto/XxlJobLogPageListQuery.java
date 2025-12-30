package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * XxlJobLog-init-入参实体.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class XxlJobLogPageListQuery extends XxlJobPageListQuery {

    /**
     * jobGroup.
     */
    private int jobGroup = -1;

    /**
     * jobId.
     */
    private int jobId = 0;

    /**
     * logStatus
     */
    private int logStatus = -1;

    /**
     * filterTime
     */
    private String filterTime;
}
