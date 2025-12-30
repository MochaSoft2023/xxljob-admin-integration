package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJobInfo-NextTrigger-入参实体.
 */
@Data
public class XxlJobInfoNextTriggerTimeParam {

    /**
     * scheduleType.
     */
    private String scheduleType;

    /**
     * scheduleConf.
     */
    private String scheduleConf;
}
