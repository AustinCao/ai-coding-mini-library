package com.mini.library.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 可配置的业务规则参数（对应 CASESPEC §4 UC-05）。
 * 从 application.yml 读取；业务规则不硬编码在 Service 里（对应书第十四章陷阱 2）。
 */
@Component
@ConfigurationProperties(prefix = "library.rule")
public class RuleConfig {

    /** 超期天数阈值（默认 30 天）：借阅记录 due_time + overdueDays 仍未还，视为超期 */
    private int overdueDays = 30;

    /** 超期本数阈值（默认 3 本）：超期记录数 >= freezeThreshold 时触发读者冻结 */
    private int freezeThreshold = 3;

    /** 续借天数（默认 15 天，对应 CASESPEC §4 UC-03） */
    private int renewDays = 15;

    public int getOverdueDays() { return overdueDays; }
    public void setOverdueDays(int overdueDays) { this.overdueDays = overdueDays; }

    public int getFreezeThreshold() { return freezeThreshold; }
    public void setFreezeThreshold(int freezeThreshold) { this.freezeThreshold = freezeThreshold; }

    public int getRenewDays() { return renewDays; }
    public void setRenewDays(int renewDays) { this.renewDays = renewDays; }
}
