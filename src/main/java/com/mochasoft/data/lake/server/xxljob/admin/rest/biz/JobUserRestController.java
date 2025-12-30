package com.mochasoft.data.lake.server.xxljob.admin.rest.biz;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobGroupMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobUserMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobGroup;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobUser;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.sso.core.annotation.XxlSso;
import com.xxl.sso.core.helper.XxlSsoHelper;
import com.xxl.sso.core.model.LoginInfo;
import com.xxl.tool.core.StringTool;
import com.xxl.tool.encrypt.SHA256Tool;
import com.xxl.tool.response.Response;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 用户管理 REST API 控制器
 * 提供用户增删改查、密码修改等接口服务
 * @author xuxueli 2019-05-04 16:39:50
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/user")  // 增加/api前缀区分REST接口
public class JobUserRestController {

    @Resource
    private XxlJobUserMapper xxlJobUserMapper;  // 成员变量添加final
    @Resource
    private XxlJobGroupMapper xxlJobGroupMapper;  // 成员变量添加final

    /**
     * 获取初始化数据（执行器列表等）
     * 原index页面所需数据，改为返回JSON格式
     */
    @GetMapping("/init")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<List<XxlJobGroup>> init() {
        final List<XxlJobGroup> groupList = xxlJobGroupMapper.findAll();
        return ReturnT.ofSuccess(groupList);
    }

    /**
     * 分页查询用户列表
     */
    @GetMapping("/page-list")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<Map<String, Object>> pageList(
            @RequestParam(value = "start", defaultValue = "0") final int start,  // 参数添加final
            @RequestParam(value = "length", defaultValue = "10") final int length,  // 参数添加final
            @RequestParam("username") final String username,  // 参数添加final
            @RequestParam("role") final int role) {  // 参数添加final

        // 分页查询
        final List<XxlJobUser> list = xxlJobUserMapper.pageList(start, length, username, role);
        final int listCount = xxlJobUserMapper.pageListCount(start, length, username, role);

        // 过滤密码（不在列表中返回）
        if (list != null && !list.isEmpty()) {
            for (final XxlJobUser item : list) {  // 增强for循环变量添加final
                item.setPassword(null);
            }
        }

        // 封装分页结果
        final Map<String, Object> result = new HashMap<>(3);
        result.put("recordsTotal", listCount);        // 总记录数
        result.put("recordsFiltered", listCount);     // 过滤后总记录数
        result.put("data", list);                     // 分页数据列表
        return ReturnT.ofSuccess(result);
    }

    /**
     * 新增用户
     */
    @PostMapping
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> add(@RequestBody final XxlJobUser xxlJobUser) {

        // 校验用户名
        final String username = xxlJobUser.getUsername();
        if (StringTool.isBlank(username)) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("user_username"));
        }
        final String trimmedUsername = username.trim();
        xxlJobUser.setUsername(trimmedUsername);
        if (!(trimmedUsername.length() >= 4 && trimmedUsername.length() <= 20)) {
            return ReturnT.ofFail(I18nUtil.getString("system_lengh_limit") + "[4-20]");
        }

        // 校验密码
        final String password = xxlJobUser.getPassword();
        if (StringTool.isBlank(password)) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("user_password"));
        }
        final String trimmedPassword = password.trim();
        if (!(trimmedPassword.length() >= 4 && trimmedPassword.length() <= 20)) {
            return ReturnT.ofFail(I18nUtil.getString("system_lengh_limit") + "[4-20]");
        }
        // 加密密码
        final String passwordHash = SHA256Tool.sha256(trimmedPassword);
        xxlJobUser.setPassword(passwordHash);

        // 校验用户名是否重复
        final XxlJobUser existUser = xxlJobUserMapper.loadByUserName(trimmedUsername);
        if (existUser != null) {
            return ReturnT.ofFail(I18nUtil.getString("user_username_repeat"));
        }

        // 保存用户
        xxlJobUserMapper.save(xxlJobUser);
        return ReturnT.ofSuccess();
    }

    /**
     * 更新用户
     */
    @PutMapping
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> update(final HttpServletRequest request, @RequestBody final XxlJobUser xxlJobUser) {

        // 禁止修改当前登录用户
        final Response<LoginInfo> loginInfoResponse = XxlSsoHelper.loginCheckWithAttr(request);
        if (loginInfoResponse.getData().getUserName().equals(xxlJobUser.getUsername())) {
            return ReturnT.ofFail(I18nUtil.getString("user_update_loginuser_limit"));
        }

        // 处理密码（若有修改）
        final String password = xxlJobUser.getPassword();
        if (StringTool.isNotBlank(password)) {
            final String trimmedPassword = password.trim();
            if (!(trimmedPassword.length() >= 4 && trimmedPassword.length() <= 20)) {
                return ReturnT.ofFail(I18nUtil.getString("system_lengh_limit") + "[4-20]");
            }
            // 加密密码
            final String passwordHash = SHA256Tool.sha256(trimmedPassword);
            xxlJobUser.setPassword(passwordHash);
        } else {
            xxlJobUser.setPassword(null);  // 不修改密码
        }

        // 更新用户
        xxlJobUserMapper.update(xxlJobUser);
        return ReturnT.ofSuccess();
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> remove(final HttpServletRequest request, @PathVariable("id") final int id) {

        // 禁止删除当前登录用户
        final Response<LoginInfo> loginInfoResponse = XxlSsoHelper.loginCheckWithAttr(request);
        if (Integer.parseInt(loginInfoResponse.getData().getUserId()) == id) {
            return ReturnT.ofFail(I18nUtil.getString("user_update_loginuser_limit"));
        }

        // 删除用户
        xxlJobUserMapper.delete(id);
        return ReturnT.ofSuccess();
    }

    /**
     * 修改当前用户密码
     */
    @PostMapping("/update-pwd")
    public ReturnT<String> updatePwd(
            final HttpServletRequest request,
            @RequestParam("password") final String password,
            @RequestParam("oldPassword") final String oldPassword) {

        // 校验原密码
        if (StringTool.isBlank(oldPassword)) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("change_pwd_field_oldpwd"));
        }
        // 校验新密码
        if (StringTool.isBlank(password)) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("change_pwd_field_newpwd"));
        }
        final String trimmedPassword = password.trim();
        if (!(trimmedPassword.length() >= 4 && trimmedPassword.length() <= 20)) {
            return ReturnT.ofFail(I18nUtil.getString("system_lengh_limit") + "[4-20]");
        }

        // 加密密码
        final String oldPasswordHash = SHA256Tool.sha256(oldPassword);
        final String newPasswordHash = SHA256Tool.sha256(trimmedPassword);

        // 校验原密码正确性
        final Response<LoginInfo> loginInfoResponse = XxlSsoHelper.loginCheckWithAttr(request);
        final XxlJobUser existUser = xxlJobUserMapper.loadByUserName(loginInfoResponse.getData().getUserName());
        if (!oldPasswordHash.equals(existUser.getPassword())) {
            return ReturnT.ofFail(I18nUtil.getString("change_pwd_field_oldpwd") + I18nUtil.getString("system_unvalid"));
        }

        // 更新密码
        existUser.setPassword(newPasswordHash);
        xxlJobUserMapper.update(existUser);

        return ReturnT.ofSuccess();
    }

}