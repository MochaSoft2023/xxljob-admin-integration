package com.mochasoft.data.lake.server.xxljob.admin.rest;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.service.XxlJobService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.sso.core.annotation.XxlSso;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 首页与通用功能 REST API 控制器
 * 提供仪表盘数据、图表信息、帮助文档、错误信息等接口服务
 * @author xuxueli 2015-12-19 16:13:16
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/index")  // 统一增加/api前缀区分REST接口
public class IndexRestController {

    public static final String HELP_INFO = """
        XXL-Job 帮助文档：
        1. 任务管理：支持CRUD、启动/暂停、手动触发等操作
        2. 执行器管理：维护执行器集群信息
        3. 日志管理：查看任务执行日志、终止运行中任务""";

    @Resource
    private XxlJobService xxlJobService;

    /**
     * 获取仪表盘数据（原首页视图数据）
     */
    @PostMapping("/dashboard")
    public ReturnT<Map<String, Object>> dashboard() {
        final Map<String, Object> dashboardMap = xxlJobService.dashboardInfo();
        return ReturnT.ofSuccess(dashboardMap);
    }

    /**
     * 获取图表统计数据
     */
    @PostMapping("/chart-info")
    public ReturnT<Map<String, Object>> chartInfo(
            @RequestParam("startDate") final Date startDate,
            @RequestParam("endDate") final Date endDate) {
        return xxlJobService.chartInfo(startDate, endDate);
    }

    /**
     * 获取帮助信息
     */
    @PostMapping("/help")
    public ReturnT<String> help() {
        // 原帮助页面内容改为返回文本信息（实际场景可返回HTML片段或结构化帮助数据）
        return ReturnT.ofSuccess(HELP_INFO);
    }

    /**
     * 获取错误信息
     */
    @PostMapping("/error")
    @XxlSso(login = false)
    public ReturnT<String> errorPage(
        final HttpServletResponse response) {
        final int statusCode = response.getStatus();
        final String exceptionMsg = "HTTP Status Code: " + statusCode;
        return ReturnT.ofFail(exceptionMsg);
    }

    /**
     * 日期参数绑定器（保留，用于解析请求中的日期参数）
     */
    @InitBinder
    public void initBinder(final WebDataBinder binder) {
        final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        dateFormat.setLenient(false);
        binder.registerCustomEditor(Date.class, new CustomDateEditor(dateFormat, true));
    }

}