package com.mini.library.service;

import com.mini.library.config.RuleConfig;
import com.mini.library.domain.FreezeAuditLog;
import com.mini.library.domain.ReaderDO;
import com.mini.library.mapper.BorrowRecordMapper;
import com.mini.library.mapper.FreezeAuditLogMapper;
import com.mini.library.mapper.ReaderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 读者服务（对应 CASESPEC §4 UC-05 读者冻结）。
 *
 * 冻结判据（来自 RuleConfig，不硬编码）：
 *   status=BORROWED 且 due_time 已过 overdueDays 天的记录 >= freezeThreshold → FROZEN
 *
 * 触发时机：还书（UC-02）完成后，通过 ReturnedEvent 异步触发（不在还书事务内执行）。
 */
@Service
public class ReaderService {

    private static final Logger log = LoggerFactory.getLogger(ReaderService.class);

    private final ReaderMapper         readerMapper;
    private final BorrowRecordMapper   borrowRecordMapper;
    private final FreezeAuditLogMapper freezeAuditLogMapper;
    private final RuleConfig           ruleConfig;

    public ReaderService(ReaderMapper readerMapper,
                         BorrowRecordMapper borrowRecordMapper,
                         FreezeAuditLogMapper freezeAuditLogMapper,
                         RuleConfig ruleConfig) {
        this.readerMapper         = readerMapper;
        this.borrowRecordMapper   = borrowRecordMapper;
        this.freezeAuditLogMapper = freezeAuditLogMapper;
        this.ruleConfig           = ruleConfig;
    }

    /**
     * 检查并在必要时冻结读者（CASESPEC §4 UC-05）。
     * 此方法异步执行，不在还书事务范围内（CASESPEC §5 约束 4：事务内禁止远程调用）。
     *
     * @param readerId 读者 ID
     */
    @Async("libraryExecutor")
    @EventListener(ReturnService.ReturnedEvent.class)
    @Transactional(rollbackFor = Exception.class)
    public void freezeIfOverdue(ReturnService.ReturnedEvent event) {
        freezeIfOverdue(event.getReaderId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void freezeIfOverdue(Long readerId) {
        ReaderDO reader = readerMapper.selectById(readerId);
        if (reader == null) {
            log.warn("冻结检查：读者不存在, readerId={}", readerId);
            return;
        }
        if ("FROZEN".equals(reader.getStatus())) {
            log.info("冻结检查：读者已冻结，跳过, readerId={}", readerId);
            return;
        }

        int overdueCount = borrowRecordMapper.countOverdue(readerId, ruleConfig.getOverdueDays());
        if (overdueCount < ruleConfig.getFreezeThreshold()) {
            log.info("冻结检查：超期记录 {}，未达阈值 {}，不冻结",
                    overdueCount, ruleConfig.getFreezeThreshold());
            return;
        }

        // 达到阈值：冻结读者并写审计日志
        readerMapper.updateStatus(readerId, "FROZEN");

        FreezeAuditLog auditLog = new FreezeAuditLog();
        auditLog.setReaderId(readerId);
        auditLog.setOverdueCount(overdueCount);
        auditLog.setReason(String.format("超期未还 %d 本（阈值 %d 本）",
                overdueCount, ruleConfig.getFreezeThreshold()));
        freezeAuditLogMapper.insert(auditLog);

        log.info("读者已冻结: readerId={}, overdueCount={}", readerId, overdueCount);
    }
}
