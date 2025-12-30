package com.mochasoft.data.lake.server.xxljob.admin.rest.biz;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mochasoft.data.lake.server.xxljob.admin.constant.Consts;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobInfoMapper;
import com.mochasoft.data.lake.server.xxljob.admin.mapper.XxlJobLogGlueMapper;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobInfo;
import com.mochasoft.data.lake.server.xxljob.admin.model.XxlJobLogGlue;
import com.mochasoft.data.lake.server.xxljob.admin.util.I18nUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.glue.GlueTypeEnum;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 任务代码 REST API 控制器
 * 提供任务代码查询和保存的接口服务
 *
 * @author xuxueli 2015-12-19 16:13:16
 */
@RestController
@RequestMapping(Consts.API_PREFIX + "/api/job-code")  // 增加api前缀区分REST接口
public class JobCodeRestController {

    @Resource
    private XxlJobInfoMapper xxlJobInfoMapper;
    @Resource
    private XxlJobLogGlueMapper xxlJobLogGlueMapper;

    /**
     * 获取任务代码信息（包含历史版本）
     *
     * @param request 请求对象
     * @param jobId   任务ID
     * @return 包含任务信息、历史代码和胶水类型枚举的响应
     */
    @GetMapping
    public ReturnT<Map<String, Object>> getJobCodeInfo(final HttpServletRequest request,
                                                       @RequestParam("jobId") final int jobId) {
        // 查询任务信息
        final XxlJobInfo jobInfo = xxlJobInfoMapper.loadById(jobId);
        if (jobInfo == null) {
            return ReturnT.ofFail(I18nUtil.getString("jobinfo_glue_jobid_unvalid"));
        }

        // 验证胶水类型有效性
        if (GlueTypeEnum.BEAN == GlueTypeEnum.match(jobInfo.getGlueType())) {
            return ReturnT.ofFail(I18nUtil.getString("jobinfo_glue_gluetype_unvalid"));
        }

        // 去掉验证任务组权限
        // 查询历史胶水代码
        final List<XxlJobLogGlue> jobLogGlues = xxlJobLogGlueMapper.findByJobId(jobId);

        // 封装返回数据
        final Map<String, Object> result = new HashMap<>(3);
        result.put("jobInfo", jobInfo);         // 任务基本信息
        result.put("jobLogGlues", jobLogGlues); // 历史代码版本
        result.put("glueTypeEnums", GlueTypeEnum.values()); // 胶水类型枚举

        return ReturnT.ofSuccess(result);
    }

    /**
     * 保存任务代码（并记录历史版本）
     *
     * @param request    请求对象
     * @param id         任务ID
     * @param glueSource 胶水代码内容
     * @param glueRemark 代码备注
     * @return 保存结果
     */
    @PostMapping("/save")
    public ReturnT<String> saveJobCode(final HttpServletRequest request,
                                       @RequestParam("id") final int id,
                                       @RequestParam("glueSource") final String glueSource,
                                       @RequestParam("glueRemark") final String glueRemark) {

        // 校验备注合法性
        if (glueRemark == null) {
            return ReturnT.ofFail(I18nUtil.getString("system_please_input") + I18nUtil.getString("jobinfo_glue_remark"));
        }
        if (glueRemark.length() < 4 || glueRemark.length() > 100) {
            return ReturnT.ofFail(I18nUtil.getString("jobinfo_glue_remark_limit"));
        }

        // 查询任务是否存在
        XxlJobInfo existsJobInfo = xxlJobInfoMapper.loadById(id);
        if (existsJobInfo == null) {
            return ReturnT.ofFail(I18nUtil.getString("jobinfo_glue_jobid_unvalid"));
        }

        // 去掉验证任务组权限
        // 更新任务代码
        existsJobInfo.setGlueSource(glueSource);
        existsJobInfo.setGlueRemark(glueRemark);
        existsJobInfo.setGlueUpdatetime(new Date());
        existsJobInfo.setUpdateTime(new Date());
        xxlJobInfoMapper.update(existsJobInfo);

        // 记录代码历史版本
        final XxlJobLogGlue xxlJobLogGlue = new XxlJobLogGlue();
        xxlJobLogGlue.setJobId(existsJobInfo.getId());
        xxlJobLogGlue.setGlueType(existsJobInfo.getGlueType());
        xxlJobLogGlue.setGlueSource(glueSource);
        xxlJobLogGlue.setGlueRemark(glueRemark);
        xxlJobLogGlue.setAddTime(new Date());
        xxlJobLogGlue.setUpdateTime(new Date());
        xxlJobLogGlueMapper.save(xxlJobLogGlue);

        // 清理超过30条的历史版本
        xxlJobLogGlueMapper.removeOld(existsJobInfo.getId(), 30);

        return ReturnT.ofSuccess();
    }

}