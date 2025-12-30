package com.mochasoft.data.lake.server.xxljob.admin.scheduler.alarm;

import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobInfo;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobLog;

/**
 * @author xuxueli 2020-01-19
 */
public interface JobAlarm {

    /**
     * job alarm
     *
     * @param info
     * @param jobLog
     * @return
     */
    public boolean doAlarm(XxlJobInfo info, XxlJobLog jobLog);

}
