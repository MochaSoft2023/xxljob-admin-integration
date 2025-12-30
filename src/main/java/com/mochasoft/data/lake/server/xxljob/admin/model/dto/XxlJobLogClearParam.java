package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJobLog-clear-入参实体.
 */
@Data
public class XxlJobLogClearParam {

    /**
     * jobGroup.
     */
    private int jobGroup;

    /**
     * jobId.
     */
    private int jobId;

    /**
     * type.
     */
    private int type;
}
