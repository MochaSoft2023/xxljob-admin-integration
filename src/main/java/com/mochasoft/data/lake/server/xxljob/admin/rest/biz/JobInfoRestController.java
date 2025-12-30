package com.mochasoft.data.lake.server.xxljob.admin.rest.biz;

import java.util.ArrayList;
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

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobGroupMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobGroup;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobInfo;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobInfoNextTriggerTimeParam;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobInfoPageListQuery;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobInfoTriggerJobParam;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.exception.XxlJobException;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.route.ExecutorRouteStrategyEnum;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.scheduler.MisfireStrategyEnum;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.scheduler.ScheduleTypeEnum;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.thread.JobScheduleHelper;
import com.mochasoft.data.lake.server.xxljob.admin.service.XxlJobService;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.enums.ExecutorBlockStrategyEnum;
import com.xxl.job.core.glue.GlueTypeEnum;
import com.xxl.job.core.util.DateUtil;
import com.xxl.tool.core.CollectionTool;
import jakarta.annotation.Resource;

/**
 * 任务信息 REST API 控制器
 * 提供任务的增删改查、状态操作等接口服务
 *
 * @author xuxueli 2015-12-19 16:13:16
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/job-info")  // 统一增加/api前缀区分REST接口
public class JobInfoRestController {

    private static final Logger logger = LoggerFactory.getLogger(JobInfoRestController.class);

    @Resource
    private XxlJobGroupMapper xxlJobGroupMapper;
    @Resource
    private XxlJobService xxlJobService;

    /**
     * 获取初始化数据（枚举字典、执行器列表等）
     * 原index方法页面所需数据，改为返回JSON数据
     *
     * @param jobGroup 任务组ID 默认-1
     * @return 初始化数据
     */
    @PostMapping("/init/{jobGroup}")
    public ReturnT<Map<String, Object>> init(
        @PathVariable("jobGroup") final int jobGroup) {

        // 封装返回数据
        final Map<String, Object> result = new HashMap<>(6);

        // 1. 枚举字典（前端下拉框数据源）
        result.put("executorRouteStrategyEnums", ExecutorRouteStrategyEnum.values());
        result.put("glueTypeEnums", GlueTypeEnum.values());
        result.put("executorBlockStrategyEnums", ExecutorBlockStrategyEnum.values());
        result.put("scheduleTypeEnums", ScheduleTypeEnum.values());
        result.put("misfireStrategyEnums", MisfireStrategyEnum.values());

        // 2. 执行器列表（去掉权限过滤）
        final List<XxlJobGroup> jobGroupList = xxlJobGroupMapper.findAll();
        if (CollectionTool.isEmpty(jobGroupList)) {
            throw new XxlJobException(I18nUtil.getString("jobgroup_empty"));
        }
        result.put("jobGroupList", jobGroupList);
        result.put("currentJobGroup", jobGroup);

        return ReturnT.ofSuccess(result);
    }

    /**
     * 分页查询任务列表
     */
    @PostMapping("/page-list")
    public ReturnT<Map<String, Object>> pageList(@RequestBody final XxlJobInfoPageListQuery query) {

        // 去掉验证任务组权限
        // 调用服务查询分页数据
        return ReturnT.ofSuccess(xxlJobService.pageList(query.getStart(),
                                                        query.getLength(),
                                                        query.getJobGroup(),
                                                        query.getTriggerStatus(),
                                                        query.getJobDesc(),
                                                        query.getExecutorHandler(),
                                                        query.getAuthor()));
    }

    /**
     * 新增任务
     */
    @PostMapping("/add")
    public ReturnT<String> add(
        @RequestBody final XxlJobInfo jobInfo) {  // 用@RequestBody接收JSON格式的任务信息
        // 去掉验证权限并设置为管理员登录信息
        // 调用服务新增
        return xxlJobService.add(jobInfo, Consts.ADMIN_LOGIN_INFO);
    }

    /**
     * 更新任务
     */
    @PostMapping("/update")
    public ReturnT<String> update(
        @RequestBody final XxlJobInfo jobInfo) {  // 用@RequestBody接收更新的任务信息
        // 去掉验证权限并设置为管理员登录信息
        // 调用服务更新
        return xxlJobService.update(jobInfo, Consts.ADMIN_LOGIN_INFO);
    }

    /**
     * 删除任务
     */
    @PostMapping("/remove/{id}")  // 路径参数传递任务ID，符合REST规范
    public ReturnT<String> remove(
        @PathVariable("id") final int id) {  // 用@PathVariable接收路径中的ID
        // 去掉获取登录信息并设置为管理员登录信息
        // 调用服务删除
        return xxlJobService.remove(id, Consts.ADMIN_LOGIN_INFO);
    }

    /**
     * 暂停任务
     */
    @PostMapping("/stop/{id}")
    public ReturnT<String> stop(
        @PathVariable("id") final int id) {
        // 去掉获取登录信息并设置为管理员登录信息
        return xxlJobService.stop(id, Consts.ADMIN_LOGIN_INFO);
    }

    /**
     * 启动任务
     */
    @PostMapping("/start/{id}")
    public ReturnT<String> start(
        @PathVariable("id") final int id) {
        // 去掉获取登录信息并设置为管理员登录信息
        return xxlJobService.start(id, Consts.ADMIN_LOGIN_INFO);
    }

    /**
     * 触发任务执行（手动触发）
     */
    @PostMapping("/trigger")
    public ReturnT<String> triggerJob(@RequestBody final XxlJobInfoTriggerJobParam param) {
        // 去掉验证权限并设置为管理员登录信息
        return xxlJobService.trigger(Consts.ADMIN_LOGIN_INFO,
                                     param.getId(),
                                     param.getExecutorParam(),
                                     param.getAddressList());
    }

    /**
     * 计算下次触发时间（最多返回5次）
     */
    @PostMapping("/next-trigger-time")
    public ReturnT<List<String>> nextTriggerTime(@RequestBody final XxlJobInfoNextTriggerTimeParam param) {

        final XxlJobInfo paramXxlJobInfo = new XxlJobInfo();
        paramXxlJobInfo.setScheduleType(param.getScheduleType());
        paramXxlJobInfo.setScheduleConf(param.getScheduleConf());

        final List<String> result = new ArrayList<>();
        try {
            Date lastTime = new Date();
            for (int i = 0; i < 5; i++) {
                lastTime = JobScheduleHelper.generateNextValidTime(paramXxlJobInfo, lastTime);
                if (lastTime != null) {
                    result.add(DateUtil.formatDateTime(lastTime));
                } else {
                    break;
                }
            }
        } catch (final Exception e) {
            logger.error("nextTriggerTime error. scheduleType = {}, scheduleConf= {}",
                         param.getScheduleType(),
                         param.getScheduleConf(),
                         e);
            return ReturnT.ofFail((I18nUtil.getString("schedule_type") + I18nUtil.getString("system_unvalid")) + e.getMessage());
        }
        return ReturnT.ofSuccess(result);
    }

}