-- XXL-JOB
-- Copyright (c) 2015-present, xuxueli.

-- 创建数据库（若不存在）
-- CREATE DATABASE IF NOT EXISTS xxl_job
--     WITH ENCODING 'UTF8'
--     LC_COLLATE 'en_US.UTF8'
--     LC_CTYPE 'en_US.UTF8';

-- 切换到目标数据库
-- \c xxl_job;

-- 设置客户端编码
SET client_encoding = 'UTF8';


DROP TABLE xxl_job_group;
DROP TABLE xxl_job_registry;
DROP TABLE xxl_job_info;
DROP TABLE xxl_job_logglue;
DROP TABLE xxl_job_log;
DROP TABLE xxl_job_log_report;
DROP TABLE xxl_job_lock;
DROP TABLE xxl_job_user;

-- —————————————————————— 执行器组与注册信息表 ——————————————————
CREATE TABLE xxl_job_group (
    id           SERIAL       NOT NULL,
    app_name     varchar(64)  NOT NULL,
    title        varchar(256)  NOT NULL,
    address_type smallint     NOT NULL DEFAULT 0,
    address_list text,
    update_time  timestamp without time zone              DEFAULT NULL,
    PRIMARY KEY (id)
);
COMMENT ON TABLE xxl_job_group IS '执行器组表，管理执行器的基本信息';
COMMENT ON COLUMN xxl_job_group.id IS '自增主键';
COMMENT ON COLUMN xxl_job_group.app_name IS '执行器AppName（唯一标识）';
COMMENT ON COLUMN xxl_job_group.title IS '执行器显示名称';
COMMENT ON COLUMN xxl_job_group.address_type IS '执行器地址类型：0=自动注册、1=手动录入';
COMMENT ON COLUMN xxl_job_group.address_list IS '执行器地址列表，多地址用逗号分隔';
COMMENT ON COLUMN xxl_job_group.update_time IS '最后更新时间';

CREATE TABLE xxl_job_registry (
    id             SERIAL        NOT NULL,
    registry_group varchar(50)   NOT NULL,
    registry_key   varchar(255)  NOT NULL,
    registry_value varchar(255)  NOT NULL,
    update_time    timestamp without time zone DEFAULT NULL,
    PRIMARY KEY (id)
)
DISTRIBUTE BY HASH (registry_group);
COMMENT ON TABLE xxl_job_registry IS '执行器注册信息表，记录执行器的动态注册地址';
COMMENT ON COLUMN xxl_job_registry.id IS '自增主键';
COMMENT ON COLUMN xxl_job_registry.registry_group IS '注册分组（如executor、admin）';
COMMENT ON COLUMN xxl_job_registry.registry_key IS '注册键（通常为执行器AppName）';
COMMENT ON COLUMN xxl_job_registry.registry_value IS '注册值（执行器具体地址，如http://ip:port）';
COMMENT ON COLUMN xxl_job_registry.update_time IS '最后注册时间（用于心跳检测）';

ALTER TABLE "xxl_job_registry" ADD CONSTRAINT "i_g_k_v" UNIQUE ("registry_group", "registry_key", "registry_value");

-- —————————————————————— 任务信息表 ——————————————————
CREATE TABLE xxl_job_info (
    id                        SERIAL        NOT NULL,
    job_group                 integer       NOT NULL,
    job_desc                  varchar(255)  NOT NULL,
    add_time                  timestamp without time zone               DEFAULT NULL,
    update_time               timestamp without time zone               DEFAULT NULL,
    author                    varchar(64)            DEFAULT NULL,
    alarm_email               varchar(255)           DEFAULT NULL,
    schedule_type             varchar(50)   NOT NULL DEFAULT 'NONE',
    schedule_conf             varchar(128)           DEFAULT NULL,
    misfire_strategy          varchar(50)   NOT NULL DEFAULT 'DO_NOTHING',
    executor_route_strategy   varchar(50)            DEFAULT NULL,
    executor_handler          varchar(255)           DEFAULT NULL,
    executor_param            varchar(512)           DEFAULT NULL,
    executor_block_strategy   varchar(50)            DEFAULT NULL,
    executor_timeout          integer       NOT NULL DEFAULT 0,
    executor_fail_retry_count integer       NOT NULL DEFAULT 0,
    glue_type                 varchar(50)   NOT NULL,
    glue_source               text,
    glue_remark               varchar(128)           DEFAULT NULL,
    glue_updatetime           timestamp without time zone               DEFAULT NULL,
    child_jobid               varchar(255)           DEFAULT NULL,
    trigger_status            smallint      NOT NULL DEFAULT 0,
    trigger_last_time         bigint        NOT NULL DEFAULT 0,
    trigger_next_time         bigint        NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);
COMMENT ON TABLE xxl_job_info IS '任务信息表，存储定时任务的配置信息';
COMMENT ON COLUMN xxl_job_info.id IS '自增主键';
COMMENT ON COLUMN xxl_job_info.job_group IS '执行器主键ID（关联xxl_job_group.id）';
COMMENT ON COLUMN xxl_job_info.job_desc IS '任务描述';
COMMENT ON COLUMN xxl_job_info.add_time IS '任务创建时间';
COMMENT ON COLUMN xxl_job_info.update_time IS '任务最后更新时间';
COMMENT ON COLUMN xxl_job_info.author IS '任务创建者';
COMMENT ON COLUMN xxl_job_info.alarm_email IS '任务失败时的报警邮箱（多个用逗号分隔）';
COMMENT ON COLUMN xxl_job_info.schedule_type IS '调度类型：NONE=无调度、CRON=CRON表达式、FIX_RATE=固定频率';
COMMENT ON COLUMN xxl_job_info.schedule_conf IS '调度配置（如CRON表达式“0 0 0 * * ? *”）';
COMMENT ON COLUMN xxl_job_info.misfire_strategy IS '调度过期策略：DO_NOTHING=忽略、FIRE_ONCE_NOW=立即执行一次';
COMMENT ON COLUMN xxl_job_info.executor_route_strategy IS '执行器路由策略：FIRST=第一个、LAST=最后一个、ROUND=轮询';
COMMENT ON COLUMN xxl_job_info.executor_handler IS '执行器任务处理器（如Spring Bean名称）';
COMMENT ON COLUMN xxl_job_info.executor_param IS '任务执行时的参数';
COMMENT ON COLUMN xxl_job_info.executor_block_strategy IS '阻塞处理策略：SERIAL_EXECUTION=串行、DISCARD_LATER=丢弃后续';
COMMENT ON COLUMN xxl_job_info.executor_timeout IS '任务执行超时时间（单位：秒，0表示不超时）';
COMMENT ON COLUMN xxl_job_info.executor_fail_retry_count IS '失败重试次数（0表示不重试）';
COMMENT ON COLUMN xxl_job_info.glue_type IS 'GLUE类型：BEAN=JavaBean、GLUE_JAVA=Java脚本';
COMMENT ON COLUMN xxl_job_info.glue_source IS 'GLUE源代码（脚本类型任务使用）';
COMMENT ON COLUMN xxl_job_info.glue_remark IS 'GLUE代码备注';
COMMENT ON COLUMN xxl_job_info.glue_updatetime IS 'GLUE代码最后更新时间';
COMMENT ON COLUMN xxl_job_info.child_jobid IS '子任务ID（多个用逗号分隔，执行完成后触发）';
COMMENT ON COLUMN xxl_job_info.trigger_status IS '调度状态：0=停止、1=运行';
COMMENT ON COLUMN xxl_job_info.trigger_last_time IS '上次调度时间（时间戳，毫秒）';
COMMENT ON COLUMN xxl_job_info.trigger_next_time IS '下次调度时间（时间戳，毫秒）';

CREATE TABLE xxl_job_logglue (
    id          SERIAL        NOT NULL,
    job_id      integer       NOT NULL,
    glue_type   varchar(50)   DEFAULT NULL,
    glue_source text,
    glue_remark varchar(128)  NOT NULL,
    add_time    timestamp without time zone     DEFAULT NULL,
    update_time timestamp without time zone     DEFAULT NULL,
    PRIMARY KEY (id)
);
COMMENT ON TABLE xxl_job_logglue IS 'GLUE代码历史表，记录任务GLUE代码的历史版本';
COMMENT ON COLUMN xxl_job_logglue.id IS '自增主键';
COMMENT ON COLUMN xxl_job_logglue.job_id IS '关联任务ID（xxl_job_info.id）';
COMMENT ON COLUMN xxl_job_logglue.glue_type IS 'GLUE类型';
COMMENT ON COLUMN xxl_job_logglue.glue_source IS 'GLUE源代码（历史版本）';
COMMENT ON COLUMN xxl_job_logglue.glue_remark IS 'GLUE版本备注（如“2024-10-09 10:00 编辑”）';
COMMENT ON COLUMN xxl_job_logglue.add_time IS '该版本GLUE创建时间';
COMMENT ON COLUMN xxl_job_logglue.update_time IS '该版本GLUE最后更新时间';

-- —————————————————————— 任务日志与报告表 ——————————————————
CREATE TABLE xxl_job_log (
    id                        BIGSERIAL     NOT NULL,
    job_group                 integer       NOT NULL,
    job_id                    integer       NOT NULL,
    executor_address          varchar(255)           DEFAULT NULL,
    executor_handler          varchar(255)           DEFAULT NULL,
    executor_param            varchar(512)           DEFAULT NULL,
    executor_sharding_param   varchar(20)            DEFAULT NULL,
    executor_fail_retry_count integer       NOT NULL DEFAULT 0,
    trigger_time              timestamp without time zone               DEFAULT NULL,
    trigger_code              integer       NOT NULL,
    trigger_msg               text,
    handle_time               timestamp without time zone               DEFAULT NULL,
    handle_code               integer       NOT NULL,
    handle_msg                text,
    alarm_status              smallint      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
)
DISTRIBUTE BY HASH (job_id);
COMMENT ON TABLE xxl_job_log IS '任务执行日志表，记录每次任务调度和执行的详细信息';
COMMENT ON COLUMN xxl_job_log.id IS '日志ID（大整数避免溢出）';
COMMENT ON COLUMN xxl_job_log.job_group IS '执行器主键ID';
COMMENT ON COLUMN xxl_job_log.job_id IS '任务ID（关联xxl_job_info.id）';
COMMENT ON COLUMN xxl_job_log.executor_address IS '本次执行的执行器地址';
COMMENT ON COLUMN xxl_job_log.executor_handler IS '本次执行的处理器';
COMMENT ON COLUMN xxl_job_log.executor_param IS '本次执行的参数';
COMMENT ON COLUMN xxl_job_log.executor_sharding_param IS '分片参数（格式：分片索引/总分片数，如1/2）';
COMMENT ON COLUMN xxl_job_log.executor_fail_retry_count IS '本次执行的失败重试次数';
COMMENT ON COLUMN xxl_job_log.trigger_time IS '调度触发时间';
COMMENT ON COLUMN xxl_job_log.trigger_code IS '调度结果码：200=成功、500=失败';
COMMENT ON COLUMN xxl_job_log.trigger_msg IS '调度日志信息（如失败原因）';
COMMENT ON COLUMN xxl_job_log.handle_time IS '任务执行开始时间';
COMMENT ON COLUMN xxl_job_log.handle_code IS '执行结果码：200=成功、500=失败';
COMMENT ON COLUMN xxl_job_log.handle_msg IS '执行日志信息（如输出、异常堆栈）';
COMMENT ON COLUMN xxl_job_log.alarm_status IS '告警状态：0=默认、1=无需告警、2=告警成功、3=告警失败';

CREATE INDEX I_trigger_time ON xxl_job_log USING btree (trigger_time);
CREATE INDEX I_handle_code ON xxl_job_log USING btree (handle_code);
CREATE INDEX I_jobid_jobgroup ON xxl_job_log USING btree (job_id, job_group);
CREATE INDEX I_job_id ON xxl_job_log USING btree (job_id);

CREATE TABLE xxl_job_log_report (
    id            SERIAL    NOT NULL,
    trigger_day   timestamp without time zone         DEFAULT NULL,
    running_count integer NOT NULL DEFAULT 0,
    suc_count     integer NOT NULL DEFAULT 0,
    fail_count    integer NOT NULL DEFAULT 0,
    update_time   timestamp without time zone         DEFAULT NULL,
    PRIMARY KEY (id)
)
DISTRIBUTE BY HASH (trigger_day);
COMMENT ON TABLE xxl_job_log_report IS '任务日志统计报表，按天统计任务执行情况';
COMMENT ON COLUMN xxl_job_log_report.id IS '自增主键';
COMMENT ON COLUMN xxl_job_log_report.trigger_day IS '统计日期（精确到天）';
COMMENT ON COLUMN xxl_job_log_report.running_count IS '当天运行中任务的日志数量';
COMMENT ON COLUMN xxl_job_log_report.suc_count IS '当天执行成功的任务日志数量';
COMMENT ON COLUMN xxl_job_log_report.fail_count IS '当天执行失败的任务日志数量';
COMMENT ON COLUMN xxl_job_log_report.update_time IS '统计数据最后更新时间';

ALTER TABLE xxl_job_log_report ADD CONSTRAINT i_trigger_day UNIQUE (trigger_day);

-- —————————————————————— 分布式锁表 ——————————————————
CREATE TABLE xxl_job_lock (
    lock_name varchar(50) NOT NULL,
    PRIMARY KEY (lock_name)
);
COMMENT ON TABLE xxl_job_lock IS '分布式锁表，用于任务调度的并发控制';
COMMENT ON COLUMN xxl_job_lock.lock_name IS '锁名称（如schedule_lock=调度锁）';

-- —————————————————————— 用户表 ——————————————————
CREATE TABLE xxl_job_user (
    id         SERIAL       NOT NULL,
    username   varchar(50)  NOT NULL,
    password   varchar(100) NOT NULL,
    token      varchar(100) DEFAULT NULL,
    role       smallint     NOT NULL,
    permission varchar(255) DEFAULT NULL,
    PRIMARY KEY (id)
)
DISTRIBUTE BY HASH (username);
COMMENT ON TABLE xxl_job_user IS '系统用户表，管理XXL-JOB的登录用户';
COMMENT ON COLUMN xxl_job_user.id IS '自增主键';
COMMENT ON COLUMN xxl_job_user.username IS '登录账号（唯一）';
COMMENT ON COLUMN xxl_job_user.password IS '密码（加密存储，默认admin/123456）';
COMMENT ON COLUMN xxl_job_user.token IS '登录令牌（有效期内免登录）';
COMMENT ON COLUMN xxl_job_user.role IS '角色：0=普通用户、1=管理员';
COMMENT ON COLUMN xxl_job_user.permission IS '权限（执行器ID列表，多个用逗号分隔，管理员为空）';

ALTER TABLE xxl_job_user ADD CONSTRAINT i_username UNIQUE (username);

-- —————————————————————— 初始化默认数据 ——————————————————
INSERT INTO xxl_job_group(app_name, title, address_type, address_list, update_time)
VALUES ('xxl-job-executor-sample', '通用执行器Sample', 0, NULL, CURRENT_TIMESTAMP),
       ('xxl-job-executor-sample-ai', 'AI执行器Sample', 0, NULL, CURRENT_TIMESTAMP);

INSERT INTO xxl_job_info(
    job_group, job_desc, add_time, update_time, author, alarm_email,
    schedule_type, schedule_conf, misfire_strategy, executor_route_strategy,
    executor_handler, executor_param, executor_block_strategy, executor_timeout,
    executor_fail_retry_count, glue_type, glue_source, glue_remark, glue_updatetime,
    child_jobid
)
VALUES (
    1, '示例任务01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'XXL', '',
    'CRON', '0 0 0 * * ? *', 'DO_NOTHING', 'FIRST',
    'demoJobHandler', '', 'SERIAL_EXECUTION', 0,
    0, 'BEAN', '', 'GLUE代码初始化', CURRENT_TIMESTAMP,
    ''
), (
    2, 'Ollama示例任务01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'XXL', '',
    'NONE', '', 'DO_NOTHING', 'FIRST',
    'ollamaJobHandler', '{
    "input": "慢SQL问题分析思路",
    "prompt": "你是一个研发工程师，擅长解决技术类问题。",
    "model": "qwen3:0.6b"
}', 'SERIAL_EXECUTION', 0,
    0, 'BEAN', '', 'GLUE代码初始化', CURRENT_TIMESTAMP,
    ''
), (
    2, 'Dify示例任务', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'XXL', '',
    'NONE', '', 'DO_NOTHING', 'FIRST',
    'difyWorkflowJobHandler', '{
    "inputs":{
        "input":"查询班级各学科前三名"
    },
    "user": "xxl-job",
    "baseUrl": "http://localhost/v1",
    "apiKey": "app-OUVgNUOQRIMokfmuJvBJoUTN"
}', 'SERIAL_EXECUTION', 0,
    0, 'BEAN', '', 'GLUE代码初始化', CURRENT_TIMESTAMP,
    ''
);

INSERT INTO xxl_job_user(username, password, role, permission)
VALUES ('admin', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 1, NULL);

INSERT INTO xxl_job_lock (lock_name)
VALUES ('schedule_lock');

COMMIT;