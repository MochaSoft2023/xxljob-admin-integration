package com.mochasoft.data.lake.server.xxljob.admin.model.dto;

import lombok.Data;

/**
 * XxlJobLog-cat-入参实体.
 */
@Data
public class XxlJobLogCatParam {

    /**
     * logId.
     */
    private long logId;

    /**
     * fromLineNum.
     */
    private int fromLineNum;
}
