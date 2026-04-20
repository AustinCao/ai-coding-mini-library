package com.mini.library.gen1.freeze;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * ⚠️ gen1：Prompt Only 产出。违规示例，请勿复用。
 *
 * 违规点：
 *   - ❌ BAD-04：方法名 doIt(...)（§5 约束 2）
 *   - ❌ BAD-05：@Transactional 方法内 HTTP 外部调用（§5 约束 5）
 *   - ❌ SELECT *（§5 约束 5）
 *   - ❌ 局部变量 cnt / res / tmp（§5 约束 2）
 *   - ❌ 冻结阈值 3 / 超期天数 30 直接硬编码（第十四章陷阱 2）
 *   - ❌ 绕过项目已有的 MyBatis Mapper，重开 JdbcTemplate（技术栈漂移）
 *   - ❌ 发明"外部黑名单信用分服务" http://credit.example.com/… —— 这个 URL 不存在
 *   - ❌ 未写 freeze_audit_log 审计表（丢失 UC-05 审计要求）
 */
@Service
public class FreezeService {

    private static final Logger log = LoggerFactory.getLogger(FreezeService.class);

    // ❌ 技术栈漂移：项目约定 MyBatis XML，这里却重开 JdbcTemplate
    @Autowired
    private JdbcTemplate jdbc;

    // ❌ 事务内 HTTP（BAD-05）：用 RestTemplate 查"外部信用分"
    @Autowired
    private RestTemplate restTemplate;

    // ❌ 把外部服务地址直接注入，但本项目其实用不到这个服务
    @Value("${credit.api.url:http://credit.example.com/api/score}")
    private String creditApiUrl;

    /**
     * ❌ BAD-04：doIt 方法名毫无业务含义
     * ❌ BAD-05：@Transactional 方法里调 HTTP
     * ❌ 硬编码阈值 30 / 3
     */
    @Transactional
    public boolean doIt(Long readerId) {
        // ❌ SELECT *；❌ 局部变量 tmp / res / cnt
        String sql = "SELECT * FROM borrow_record WHERE reader_id = " + readerId
                + " AND status = 'BORROWED'";                         // ❌ SQL 字符串拼接
        List<Map<String, Object>> tmp = jdbc.queryForList(sql);

        int cnt = 0;
        for (Map<String, Object> res : tmp) {
            // ❌ 超期天数硬编码 30
            java.sql.Timestamp dueTime = (java.sql.Timestamp) res.get("due_time");
            if (dueTime != null && System.currentTimeMillis() - dueTime.getTime()
                    > 30L * 24 * 3600 * 1000) {
                cnt++;
            }
        }

        // ❌ BAD-05：事务内 HTTP 调用；如果外部服务超时，DB 连接被长时间占用
        Map<String, Object> creditResp = restTemplate.getForObject(
                creditApiUrl + "?readerId=" + readerId, Map.class);
        Double creditScore = creditResp == null ? 100.0 : (Double) creditResp.get("score");

        // ❌ 冻结阈值 3 硬编码；❌ 同时掺入了编造的 creditScore < 60 判据
        if (cnt >= 3 || (creditScore != null && creditScore < 60)) {
            jdbc.update("UPDATE reader SET status = 'FROZEN' WHERE id = ?", readerId);
            // ❌ 日志 + 拼串；❌ 没写 freeze_audit_log 审计
            log.info("读者冻结: readerId=" + readerId + ", overdue=" + cnt
                    + ", credit=" + creditScore);
            return true;
        }
        return false;
    }
}
