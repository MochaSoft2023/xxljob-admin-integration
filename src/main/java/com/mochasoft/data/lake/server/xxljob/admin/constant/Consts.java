package com.mochasoft.data.lake.server.xxljob.admin.constant;

import java.util.Collections;

import org.apache.groovy.util.Maps;

import com.xxl.sso.core.model.LoginInfo;

public class Consts {

    public static final String ADMIN_ROLE = "ADMIN";

    public static final String API_PREFIX = "/xxl-job-admin";

    public static final LoginInfo ADMIN_LOGIN_INFO = new LoginInfo("1",
                                                                   "admin",
                                                                   null,
                                                                   Maps.of("jobGroups", null),
                                                                   Collections.singletonList(ADMIN_ROLE),
                                                                   null,
                                                                   0,
                                                                   "");

}
