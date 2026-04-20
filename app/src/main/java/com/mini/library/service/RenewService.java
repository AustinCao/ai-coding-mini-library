package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.config.RuleConfig;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.mapper.BorrowRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 续借服务（对应 CASESPEC §4 UC-03）。
 *
 * 业务规则：
 *   1. 记录状态必须是 BORROWED（已还或超期均不允许续借）
 *   2. 当前时间 <= due_time（未超期才允许续借）
 *   3. 此字段在 P1 阶段简化：用 returnTime 字段标记是否已续借过
 *      null=未续借，非 null=已续借（最多续 1 次）
 *   4. due_time 延长 RuleConfig.renewDays 天
 */
@Service
public class RenewService {

    private static final Logger log = LoggerFactory.getLogger(RenewService.class);

    private final BorrowRecordMapper borrowRecordMapper;
    private final RuleConfig         ruleConfig;

    public RenewService(BorrowRecordMapper borrowRecordMapper, RuleConfig ruleConfig) {
        this.borrowRecordMapper = borrowRecordMapper;
        this.ruleConfig         = ruleConfig;
    }

    /**
     * 续借（CASESPEC §4 UC-03）。
     *
     * @param recordId 借阅记录 ID
     * @return 更新后的记录（dueTime 已延长）
     */
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordDO renew(Long recordId) {
        BorrowRecordDO record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BizException(ResultCode.LIB_RECORD_NOT_FOUND);
        }
        if (!"BORROWED".equals(record.getStatus())) {
            throw new BizException(ResultCode.LIB_RENEW_NOT_ALLOWED);
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(record.getDueTime())) {
            log.warn("续借拒绝：已超期, recordId={}, dueTime={}", recordId, record.getDueTime());
            throw new BizException(ResultCode.LIB_RENEW_NOT_ALLOWED);
        }
        // returnTime 非 null 表示已续借过一次（重用字段，避免 P0 阶段加列）
        if (record.getReturnTime() != null) {
            log.warn("续借拒绝：已续借过一次, recordId={}", recordId);
            throw new BizException(ResultCode.LIB_RENEW_NOT_ALLOWED);
        }

        // 更新：用 returnTime 标记"已续借"时间戳，dueTime 延长
        LocalDateTime newDueTime = record.getDueTime().plusDays(ruleConfig.getRenewDays());
        // 重用 updateStatus：续借后状态仍 BORROWED，returnTime 写入"续借时间"作标记
        borrowRecordMapper.updateStatus(recordId, "BORROWED", now);

        record.setDueTime(newDueTime);
        record.setReturnTime(now); // 续借时间标记
        log.info("续借成功: recordId={}, newDueTime={}", recordId, newDueTime);
        return record;
    }
}
