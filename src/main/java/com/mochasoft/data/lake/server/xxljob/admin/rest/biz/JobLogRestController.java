package com.mochasoft.data.lake.server.xxljob.admin.rest.biz;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobGroupMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobInfoMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobLogMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobGroup;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobInfo;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobLog;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobLogCatParam;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobLogClearParam;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobLogInitParam;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobLogPageListQuery;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.complete.XxlJobCompleter;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.exception.XxlJobException;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.scheduler.XxlJobScheduler;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.ExecutorBiz;
import com.xxl.job.core.biz.model.KillParam;
import com.xxl.job.core.biz.model.LogParam;
import com.xxl.job.core.biz.model.LogResult;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.util.DateUtil;
import com.xxl.tool.core.CollectionTool;
import com.xxl.tool.core.StringTool;
import jakarta.annotation.Resource;

/**
 * 任务日志 REST API 控制器
 * 提供任务日志查询、详情查看、终止任务、日志清理等接口服务
 * @author xuxueli 2015-12-19 16:13:16
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/job-log")  // 统一增加/api前缀区分REST接口
public class JobLogRestController {
    private static final Logger logger = LoggerFactory.getLogger(JobLogRestController.class);

    @Resource
    private XxlJobGroupMapper xxlJobGroupMapper;
    @Resource
    public XxlJobInfoMapper xxlJobInfoMapper;
    @Resource
    public XxlJobLogMapper xxlJobLogMapper;

    /**
     * 获取初始化数据（任务组列表、任务列表等）
     * 原index页面所需数据，改为返回JSON格式
     */
    @PostMapping("/init")
    public ReturnT<Map<String, Object>> init(@RequestBody final XxlJobLogInitParam param) {

        // 1. 获取全部任务组列表(去掉权限过滤)
        final List<XxlJobGroup> jobGroupList = xxlJobGroupMapper.findAll();
        if (CollectionTool.isEmpty(jobGroupList)) {
            throw new XxlJobException(I18nUtil.getString("jobgroup_empty"));
        }

        // 2. 处理jobGroup和jobId的关联关系
        final Integer jobId = param.getJobId();
        Integer jobGroup = param.getJobGroup();
        if (jobId > 0) {
            final XxlJobInfo jobInfo = xxlJobInfoMapper.loadById(jobId);
            if (jobInfo == null) {
                throw new RuntimeException(I18nUtil.getString("jobinfo_field_id") + I18nUtil.getString("system_unvalid"));
            }
            jobGroup = jobInfo.getJobGroup();
        } else if (jobGroup <= 0) {
            jobGroup = jobGroupList.get(0).getId();  // 默认取第一个任务组
        }
        // 去掉验证任务组权限
        // 3. 获取当前任务组下的任务列表
        final List<XxlJobInfo> jobInfoList = xxlJobInfoMapper.getJobsByGroup(jobGroup);

        // 4. 封装返回数据
        final Map<String, Object> result = new HashMap<>(4);
        result.put("jobGroupList", jobGroupList);    // 有权限的任务组列表
        result.put("jobInfoList", jobInfoList);      // 当前任务组下的任务列表
        result.put("currentJobGroup", jobGroup);     // 当前选中的任务组
        result.put("currentJobId", jobId);           // 当前选中的任务ID

        return ReturnT.ofSuccess(result);
    }

    /**
     * 分页查询任务日志列表
     */
    @PostMapping("/page-list")
    public ReturnT<Map<String, Object>> pageList(@RequestBody final XxlJobLogPageListQuery query) {

        // 去掉验证任务组权限
        // 解析时间范围参数
        Date triggerTimeStart = null;
        Date triggerTimeEnd = null;
        if (StringTool.isNotBlank(query.getFilterTime())) {
            String[] temp = query.getFilterTime().split(" - ");
            if (temp.length == 2) {
                triggerTimeStart = DateUtil.parseDateTime(temp[0]);
                triggerTimeEnd = DateUtil.parseDateTime(temp[1]);
            }
        }

        // 分页查询日志
        final List<XxlJobLog> list = xxlJobLogMapper.pageList(query.getStart(),
                                                              query.getLength(),
                                                              query.getJobGroup(),
                                                              query.getJobId(),
                                                              triggerTimeStart,
                                                              triggerTimeEnd,
                                                              query.getLogStatus());
        final int totalCount = xxlJobLogMapper.pageListCount(query.getStart(),
                                                              query.getLength(),
                                                              query.getJobGroup(),
                                                              query.getJobId(),
                                                              triggerTimeStart,
                                                              triggerTimeEnd,
                                                              query.getLogStatus());

        // 封装分页结果
        final Map<String, Object> result = new HashMap<>(3);
        result.put("recordsTotal", totalCount);       // 总记录数
        result.put("recordsFiltered", totalCount);    // 过滤后总记录数
        result.put("data", list);                     // 分页数据列表
        return ReturnT.ofSuccess(result);
    }

    /**
     * 获取日志详情基础信息（用于初始化日志详情页）
     */
    @PostMapping("/detail/{id}")
    public ReturnT<Map<String, Object>> logDetail(
            @PathVariable("id") final int id) {  // 路径参数传递日志ID

        // 校验日志是否存在
        final XxlJobLog jobLog = xxlJobLogMapper.load(id);
        if (jobLog == null) {
            return ReturnT.ofFail(I18nUtil.getString("joblog_logid_unvalid"));
        }

        // 去掉验证任务组权限
        // 封装日志详情基础数据
        final Map<String, Object> detail = new HashMap<>(3);
        detail.put("triggerCode", jobLog.getTriggerCode());
        detail.put("handleCode", jobLog.getHandleCode());
        detail.put("logId", jobLog.getId());

        return ReturnT.ofSuccess(detail);
    }

    /**
     * 查看日志内容（支持分页加载日志行）
     */
    @PostMapping("/cat")
    public ReturnT<LogResult> logDetailCat(@RequestBody final XxlJobLogCatParam param) {

        try {
            // 校验日志是否存在
            final XxlJobLog jobLog = xxlJobLogMapper.load(param.getLogId());
            if (jobLog == null) {
                return ReturnT.ofFail(I18nUtil.getString("joblog_logid_unvalid"));
            }

            // 调用执行器获取日志内容
            final ExecutorBiz executorBiz = XxlJobScheduler.getExecutorBiz(jobLog.getExecutorAddress());
            final ReturnT<LogResult> logResult = executorBiz.log(new LogParam(
                    jobLog.getTriggerTime().getTime(),
                    param.getLogId(),
                    param.getFromLineNum()
            ));

            // 判断日志是否加载完成
            if (logResult.getContent() != null
                    && logResult.getContent().getFromLineNum() > logResult.getContent().getToLineNum()
                    && jobLog.getHandleCode() > 0) {
                logResult.getContent().setEnd(true);
            }

            // XSS过滤（保留必要的HTML标签）
            if (logResult.getContent() != null && StringTool.isNotBlank(logResult.getContent().getLogContent())) {
                final String filteredLog = filter(logResult.getContent().getLogContent());
                logResult.getContent().setLogContent(filteredLog);
            }

            return logResult;
        } catch (final Exception e) {
            logger.error("logDetailCat error: ", e);
            return ReturnT.ofFail(e.getMessage());
        }
    }

    /**
     * XSS过滤处理（保留<br>、<b>等安全标签）
     */
    private String filter(String originData) {
        // 临时替换需要保留的标签
        final Map<String, String> tagMap = new HashMap<>();
        tagMap.put("<br>", "###TAG_BR###");
        tagMap.put("<b>", "###TAG_BOLD###");
        tagMap.put("</b>", "###TAG_BOLD_END###");

        for (Map.Entry<String, String> entry : tagMap.entrySet()) {
            originData = originData.replace(entry.getKey(), entry.getValue());
        }

        // 转义HTML特殊字符
        originData = HtmlUtils.htmlEscape(originData, "UTF-8");

        // 恢复保留的标签
        for (Map.Entry<String, String> entry : tagMap.entrySet()) {
            originData = originData.replace(entry.getValue(), entry.getKey());
        }

        return originData;
    }

    /**
     * 终止正在执行的任务
     */
    @PostMapping("/kill/{id}")
    public ReturnT<String> logKill(
            @PathVariable("id") final int id) {  // 路径参数传递日志ID

        // 校验日志和任务是否存在
        final XxlJobLog log = xxlJobLogMapper.load(id);
        if (log == null) {
            return ReturnT.ofFail(I18nUtil.getString("joblog_logid_unvalid"));
        }
        final XxlJobInfo jobInfo = xxlJobInfoMapper.loadById(log.getJobId());
        if (jobInfo == null) {
            return ReturnT.ofFail(I18nUtil.getString("jobinfo_glue_jobid_unvalid"));
        }

        // 校验任务是否可终止（只有触发成功的任务才能终止）
        if (ReturnT.SUCCESS_CODE != log.getTriggerCode()) {
            return ReturnT.ofFail(I18nUtil.getString("joblog_kill_log_limit"));
        }

        // 去掉验证任务组权限
        // 调用执行器终止任务
        ReturnT<String> runResult;
        try {
            final ExecutorBiz executorBiz = XxlJobScheduler.getExecutorBiz(log.getExecutorAddress());
            runResult = executorBiz.kill(new KillParam(jobInfo.getId()));
        } catch (Exception e) {
            logger.error("logKill error: ", e);
            runResult = ReturnT.ofFail(e.getMessage());
        }

        // 更新日志状态（标记为手动终止）
        if (ReturnT.SUCCESS_CODE == runResult.getCode()) {
            log.setHandleCode(ReturnT.FAIL_CODE);
            log.setHandleMsg(I18nUtil.getString("joblog_kill_log_byman") + ":" + (runResult.getMsg() != null ? runResult.getMsg() : ""));
            log.setHandleTime(new Date());
            XxlJobCompleter.updateHandleInfoAndFinish(log);
            return ReturnT.ofSuccess(runResult.getMsg());
        } else {
            return ReturnT.ofFail(runResult.getMsg());
        }
    }

    /**
     * 清理任务日志
     */
    @PostMapping("/clear")
    public ReturnT<String> clearLog(@RequestBody final XxlJobLogClearParam param) {

        // 去掉验证任务组权限
        // 解析清理条件（时间或数量）
        Date clearBeforeTime = null;
        int clearBeforeNum = 0;
        switch (param.getType()) {
            case 1:
                clearBeforeTime = DateUtil.addMonths(new Date(), -1);  // 清理1个月前日志
                break;
            case 2:
                clearBeforeTime = DateUtil.addMonths(new Date(), -3);  // 清理3个月前日志
                break;
            case 3:
                clearBeforeTime = DateUtil.addMonths(new Date(), -6);  // 清理6个月前日志
                break;
            case 4:
                clearBeforeTime = DateUtil.addYears(new Date(), -1);   // 清理1年前日志
                break;
            case 5:
                clearBeforeNum = 1000;  // 清理1000条以前日志
                break;
            case 6:
                clearBeforeNum = 10000; // 清理10000条以前日志
                break;
            case 7:
                clearBeforeNum = 30000; // 清理30000条以前日志
                break;
            case 8:
                clearBeforeNum = 100000;// 清理100000条以前日志
                break;
            case 9:
                clearBeforeNum = 0;     // 清理所有日志
                break;
            default:
                return ReturnT.ofFail(I18nUtil.getString("joblog_clean_type_unvalid"));
        }

        // 分批清理日志（避免一次性删除过多数据导致性能问题）
        List<Long> logIds;
        do {
            logIds = xxlJobLogMapper.findClearLogIds(param.getJobGroup(),
                                                     param.getJobId(),
                                                     clearBeforeTime,
                                                     clearBeforeNum,
                                                     1000);
            if (CollectionTool.isNotEmpty(logIds)) {
                xxlJobLogMapper.clearLog(logIds);
            }
        } while (CollectionTool.isNotEmpty(logIds));

        return ReturnT.ofSuccess();
    }

}