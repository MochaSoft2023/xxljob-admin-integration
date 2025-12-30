package com.mochasoft.data.lake.server.xxljob.admin.rest.biz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobGroupMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobInfoMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobRegistryMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobGroup;
import com.mochasoft.data.lake.server.xxljob.admin.model.dto.XxlJobGroupPageListQuery;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobRegistry;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.enums.RegistryConfig;
import com.xxl.sso.core.annotation.XxlSso;
import com.xxl.tool.core.CollectionTool;
import com.xxl.tool.core.StringTool;
import jakarta.annotation.Resource;

/**
 * 任务分组 REST API 控制器
 * 提供任务分组的增删改查接口服务
 *
 * @author xuxueli 2016-10-02 20:52:56
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/job-group")  // 增加api前缀区分REST接口
public class JobGroupRestController {

    @Resource
    public XxlJobInfoMapper xxlJobInfoMapper;
    @Resource
    public XxlJobGroupMapper xxlJobGroupMapper;
    @Resource
    private XxlJobRegistryMapper xxlJobRegistryMapper;

    /**
     * 分页查询任务分组列表
     *
     * @param query 分页查询参数
     * @return 分页数据（包含总条数、列表数据）
     */
    @PostMapping("/page-list")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<Map<String, Object>> pageList(@RequestBody final XxlJobGroupPageListQuery query) {

        // 分页查询
        final List<XxlJobGroup> list = xxlJobGroupMapper.pageList(query.getStart(),
                                                                  query.getLength(),
                                                                  query.getAppName(),
                                                                  query.getTitle());
        final int totalCount = xxlJobGroupMapper.pageListCount(query.getStart(),
                                                               query.getLength(),
                                                               query.getAppName(),
                                                               query.getTitle());

        // 封装分页结果（兼容前端表格组件数据格式）
        final Map<String, Object> result = new HashMap<>(3);
        result.put("recordsTotal", totalCount);       // 总记录数
        result.put("recordsFiltered", totalCount);    // 过滤后总记录数
        result.put("data", list);                     // 分页数据列表
        return ReturnT.ofSuccess(result);
    }

    /**
     * 创建任务分组
     *
     * @param xxlJobGroup 任务分组信息（JSON格式）
     * @return 操作结果
     */
    @PostMapping("/save")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> save(@RequestBody final XxlJobGroup xxlJobGroup) {

        // 参数校验
        if (StringTool.isBlank(xxlJobGroup.getAppname())) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + "AppName");
        }
        if (xxlJobGroup.getAppname()
                .length() < 4 || xxlJobGroup.getAppname()
                                     .length() > 64) {
            return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_appname_length"));
        }
        if (xxlJobGroup.getAppname()
                .contains(">") || xxlJobGroup.getAppname()
                .contains("<")) {
            return ReturnT.ofFail("AppName" + I18nUtil.getString("system_unvalid"));
        }
        if (StringTool.isBlank(xxlJobGroup.getTitle())) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("jobgroup_field_title"));
        }
        if (xxlJobGroup.getTitle()
                .contains(">") || xxlJobGroup.getTitle()
                .contains("<")) {
            return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_title") + I18nUtil.getString("system_unvalid"));
        }
        if (xxlJobGroup.getAddressType() != 0) {
            // 手动录入地址模式校验
            if (StringTool.isBlank(xxlJobGroup.getAddressList())) {
                return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_addressType_limit"));
            }
            if (xxlJobGroup.getAddressList()
                    .contains(">") || xxlJobGroup.getAddressList()
                    .contains("<")) {
                return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_registryList") + I18nUtil.getString("system_unvalid"));
            }
            // 校验地址格式（非空）
            String[] addresses = xxlJobGroup.getAddressList()
                .split(",");
            for (String address : addresses) {
                if (StringTool.isBlank(address)) {
                    return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_registryList_unvalid"));
                }
            }
        }

        // 保存分组信息
        xxlJobGroup.setUpdateTime(new Date());
        final int ret = xxlJobGroupMapper.save(xxlJobGroup);
        return ret > 0 ? ReturnT.ofSuccess() : ReturnT.ofFail();
    }

    /**
     * 更新任务分组
     *
     * @param xxlJobGroup 任务分组信息（JSON格式，包含ID）
     * @return 操作结果
     */
    @PostMapping("/update")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> update(@RequestBody final XxlJobGroup xxlJobGroup) {

        // 参数校验
        if (StringTool.isBlank(xxlJobGroup.getAppname())) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + "AppName");
        }
        if (xxlJobGroup.getAppname()
                .length() < 4 || xxlJobGroup.getAppname()
                                     .length() > 64) {
            return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_appname_length"));
        }
        if (StringTool.isBlank(xxlJobGroup.getTitle())) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("jobgroup_field_title"));
        }

        // 处理地址信息（自动注册/手动录入）
        if (xxlJobGroup.getAddressType() == 0) {
            // 自动注册模式：从注册中心同步地址
            final List<String> registryList = findRegistryByAppName(xxlJobGroup.getAppname());
            final String addressListStr = CollectionTool.isNotEmpty(registryList) ?
                String.join(",", registryList) : null;
            xxlJobGroup.setAddressList(addressListStr);
        } else {
            // 手动录入模式：校验地址格式
            if (StringTool.isBlank(xxlJobGroup.getAddressList())) {
                return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_addressType_limit"));
            }
            final String[] addresses = xxlJobGroup.getAddressList()
                .split(",");
            for (String address : addresses) {
                if (StringTool.isBlank(address)) {
                    return ReturnT.ofFail(I18nUtil.getString("jobgroup_field_registryList_unvalid"));
                }
            }
        }

        // 更新分组信息
        xxlJobGroup.setUpdateTime(new Date());
        final int ret = xxlJobGroupMapper.update(xxlJobGroup);
        return ret > 0 ? ReturnT.ofSuccess() : ReturnT.ofFail();
    }

    /**
     * 根据应用名查询注册的执行器地址
     *
     * @param appnameParam 应用名
     * @return 地址列表
     */
    private List<String> findRegistryByAppName(final String appnameParam) {

        final Map<String, List<String>> appAddressMap = new HashMap<>();
        final List<XxlJobRegistry> registryList = xxlJobRegistryMapper.findAll(RegistryConfig.DEAD_TIMEOUT, System.currentTimeMillis());

        if (CollectionTool.isNotEmpty(registryList)) {
            for (XxlJobRegistry registry : registryList) {
                // 只处理执行器类型的注册信息
                if (!RegistryConfig.RegistType.EXECUTOR.name()
                    .equals(registry.getRegistryGroup())) {
                    continue;
                }
                // 按应用名分组收集地址
                final String appname = registry.getRegistryKey();
                final List<String> addresses = appAddressMap.computeIfAbsent(appname, k -> new ArrayList<>());
                if (!addresses.contains(registry.getRegistryValue())) {
                    addresses.add(registry.getRegistryValue());
                }
            }
        }
        return appAddressMap.getOrDefault(appnameParam, Collections.emptyList());
    }

    /**
     * 删除任务分组
     *
     * @param id 分组ID
     * @return 操作结果
     */
    @PostMapping("/remove/{id}")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<String> remove(@PathVariable("id") final int id) {

        // 校验：如果分组下有任务，不允许删除
        final int jobCount = xxlJobInfoMapper.pageListCount(0, 10, id, -1, null, null, null);
        if (jobCount > 0) {
            return ReturnT.ofFail(I18nUtil.getString("jobgroup_del_limit_0"));
        }

        // 校验：至少保留一个分组
        final List<XxlJobGroup> allGroups = xxlJobGroupMapper.findAll();
        if (allGroups.size() == 1) {
            return ReturnT.ofFail(I18nUtil.getString("jobgroup_del_limit_1"));
        }

        // 执行删除
        final int ret = xxlJobGroupMapper.remove(id);
        return ret > 0 ? ReturnT.ofSuccess() : ReturnT.ofFail();
    }

    /**
     * 根据ID查询任务分组详情
     *
     * @param id 分组ID
     * @return 分组详情
     */
    @PostMapping("/load-by-id/{id}")
    @XxlSso(role = Consts.ADMIN_ROLE)
    public ReturnT<XxlJobGroup> loadById(@PathVariable("id") final int id) {

        final XxlJobGroup jobGroup = xxlJobGroupMapper.load(id);
        return jobGroup != null ? ReturnT.ofSuccess(jobGroup) : ReturnT.ofFail();
    }

}