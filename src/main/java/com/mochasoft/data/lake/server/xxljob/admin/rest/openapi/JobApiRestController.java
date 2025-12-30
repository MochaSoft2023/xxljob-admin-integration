package com.mochasoft.data.lake.server.xxljob.admin.rest.openapi;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.scheduler.conf.XxlJobAdminConfig;
import com.xxl.job.core.biz.AdminBiz;
import com.xxl.job.core.biz.model.HandleCallbackParam;
import com.xxl.job.core.biz.model.RegistryParam;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.util.XxlJobRemotingUtil;
import com.xxl.sso.core.annotation.XxlSso;
import com.xxl.tool.core.StringTool;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 开放API REST控制器
 * 提供任务回调、执行器注册/注销等接口服务
 * @author xuxueli on 17/5/10
 */
@RestController
@RequestMapping(Consts.API_PREFIX +"/api")
public class JobApiRestController {

    private static final String ERROR_INVALID_TOKEN = "The access token is wrong.";

    @Resource
    private AdminBiz adminBiz;

    /**
     * 任务回调接口（执行器回调任务结果）
     */
    @PostMapping("/callback")
    @XxlSso(login = false)
    public ReturnT<String> callback(
            final HttpServletRequest request,
            @RequestBody final List<HandleCallbackParam> callbackParamList) {  // 直接接收解析后的对象
        // 验证访问令牌
        if (!validateAccessToken(request)) {
            return ReturnT.ofFail(ERROR_INVALID_TOKEN);
        }
        // 调用业务逻辑
        return adminBiz.callback(callbackParamList);
    }

    /**
     * 执行器注册接口
     */
    @PostMapping("/registry")
    @XxlSso(login = false)
    public ReturnT<String> registry(
            final HttpServletRequest request,
            @RequestBody final RegistryParam registryParam) {  // 直接接收解析后的对象
        // 验证访问令牌
        if (!validateAccessToken(request)) {
            return ReturnT.ofFail(ERROR_INVALID_TOKEN);
        }
        // 调用业务逻辑
        return adminBiz.registry(registryParam);
    }

    /**
     * 执行器注销接口
     */
    @PostMapping("/registryRemove")
    @XxlSso(login = false)
    public ReturnT<String> registryRemove(
            final HttpServletRequest request,
            @RequestBody final RegistryParam registryParam) {  // 直接接收解析后的对象
        // 验证访问令牌
        if (!validateAccessToken(request)) {
            return ReturnT.ofFail(ERROR_INVALID_TOKEN);
        }
        // 调用业务逻辑
        return adminBiz.registryRemove(registryParam);
    }

    /**
     * 访问令牌验证
     */
    private boolean validateAccessToken(final HttpServletRequest request) {
        final String configAccessToken = XxlJobAdminConfig.getAdminConfig().getAccessToken();
        // 若配置了令牌，则验证请求头中的令牌
        if (StringTool.isNotBlank(configAccessToken)) {
            final String requestToken = request.getHeader(XxlJobRemotingUtil.XXL_JOB_ACCESS_TOKEN);
            return configAccessToken.equals(requestToken);
        }
        // 未配置令牌则直接通过
        return true;
    }

}