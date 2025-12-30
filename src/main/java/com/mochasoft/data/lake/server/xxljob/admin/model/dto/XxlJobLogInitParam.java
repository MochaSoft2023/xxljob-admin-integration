package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJobLog-init-入参实体.
 */
@Data
public class XxlJobLogInitParam {

    /**
     * jobGroup.
     */
    private Integer jobGroup = 0;

    /**
     * jobId.
     */
    private Integer jobId = 0;
}
