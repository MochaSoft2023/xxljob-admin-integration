package com.mochasoft.data.lake.server.xxljob.admin.rest.login;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobUserMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobUser;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.sso.core.annotation.XxlSso;
import com.xxl.sso.core.helper.XxlSsoHelper;
import com.xxl.sso.core.model.LoginInfo;
import com.xxl.tool.core.StringTool;
import com.xxl.tool.encrypt.SHA256Tool;
import com.xxl.tool.id.UUIDTool;
import com.xxl.tool.response.Response;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 登录认证 REST API 控制器
 * 提供登录状态检查、登录提交、登出等接口服务
 * @author xuxueli 2015-12-19 16:13:16
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/auth")  // 增加/api前缀区分REST接口
public class LoginRestController {

    @Resource
    private XxlJobUserMapper xxlJobUserMapper;

    /**
     * 检查登录状态
     * 原登录页面逻辑改为返回登录状态信息（是否已登录）
     */
    @GetMapping("/login")
    @XxlSso(login = false)
    public ReturnT<Boolean> checkLoginStatus(final HttpServletRequest request) {
        // 检查SSO登录状态
        final Response<LoginInfo> loginInfoResponse = XxlSsoHelper.loginCheckWithAttr(request);
        if (loginInfoResponse.isSuccess()) {
            // 已登录
            return ReturnT.ofSuccess(true);
        } else {
            // 未登录
            return ReturnT.ofSuccess(false);
        }
    }

    /**
     * 执行登录操作
     */
    @PostMapping("/do-login")
    @XxlSso(login = false)
    public ReturnT<String> doLogin(
            final HttpServletResponse response,
            @RequestParam("userName") final String userName,
            @RequestParam("password") final String password,
            @RequestParam(value = "ifRemember", required = false) final String ifRemember) {

        // 处理"记住我"参数
        final boolean ifRem = StringTool.isNotBlank(ifRemember) && "on".equals(ifRemember);

        // 校验用户名密码非空
        if (StringTool.isBlank(userName) || StringTool.isBlank(password)) {
            return ReturnT.ofFail(I18nUtil.getString("login_param_empty"));
        }

        // 验证用户是否存在
        final XxlJobUser xxlJobUser = xxlJobUserMapper.loadByUserName(userName);
        if (xxlJobUser == null) {
            return ReturnT.ofFail(I18nUtil.getString("login_param_unvalid"));
        }

        // 验证密码（SHA256加密比对）
        final String passwordHash = SHA256Tool.sha256(password);
        if (!passwordHash.equals(xxlJobUser.getPassword())) {
            return ReturnT.ofFail(I18nUtil.getString("login_param_unvalid"));
        }

        // 执行SSO登录（设置cookie）
        final LoginInfo loginInfo = new LoginInfo(String.valueOf(xxlJobUser.getId()), UUIDTool.getSimpleUUID());
        final Response<String> ssoResult = XxlSsoHelper.loginWithCookie(loginInfo, response, ifRem);

        return ReturnT.of(ssoResult.getCode(), ssoResult.getMsg());
    }

    /**
     * 执行登出操作
     */
    @PostMapping("/logout")
    @XxlSso(login = false)
    public ReturnT<String> logout(
            final HttpServletRequest request,
            final HttpServletResponse response) {

        // 执行SSO登出（清除cookie）
        final Response<String> ssoResult = XxlSsoHelper.logoutWithCookie(request, response);
        return ReturnT.of(ssoResult.getCode(), ssoResult.getMsg());
    }

}