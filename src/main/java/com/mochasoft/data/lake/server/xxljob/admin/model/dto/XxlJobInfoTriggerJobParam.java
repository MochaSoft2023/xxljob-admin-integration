package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJobInfo-TriggerJob-入参实体.
 */
@Data
public class XxlJobInfoTriggerJobParam {

    /**
     * id.
     */
    private int id;

    /**
     * executorParam.
     */
    private String executorParam;

    /**
     * addressList
     */
    private String addressList;
}
