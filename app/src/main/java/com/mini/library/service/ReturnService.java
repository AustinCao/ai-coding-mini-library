package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.mapper.BookMapper;
import com.mini.library.mapper.BorrowRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 还书服务（对应 CASESPEC §4 UC-02）。
 *
 * 业务规则：
 *   1. 借阅记录必须存在且状态为 BORROWED
 *   2. 归还时间 > due_time 则记为超期，status 置 OVERDUE；否则置 RETURNED
 *   3. available_copies + 1
 *   4. 还书完成后发布 ReturnedEvent，由 ReaderService 异步判断是否触发冻结（UC-05）
 */
@Service
public class ReturnService {

    private static final Logger log = LoggerFactory.getLogger(ReturnService.class);

    private final BorrowRecordMapper      borrowRecordMapper;
    private final BookMapper              bookMapper;
    private final ApplicationEventPublisher eventPublisher;

    public ReturnService(BorrowRecordMapper borrowRecordMapper,
                         BookMapper bookMapper,
                         ApplicationEventPublisher eventPublisher) {
        this.borrowRecordMapper = borrowRecordMapper;
        this.bookMapper         = bookMapper;
        this.eventPublisher     = eventPublisher;
    }

    /**
     * 还书（CASESPEC §4 UC-02）。
     *
     * @param recordId 借阅记录 ID
     * @return 更新后的记录
     */
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordDO returnBook(Long recordId) {
        BorrowRecordDO record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BizException(ResultCode.LIB_RECORD_NOT_FOUND);
        }
        if (!"BORROWED".equals(record.getStatus())) {
            throw new BizException(ResultCode.LIB_RECORD_ALREADY_RETURNED);
        }

        LocalDateTime now = LocalDateTime.now();
        boolean overdue = now.isAfter(record.getDueTime());
        String newStatus = overdue ? "OVERDUE" : "RETURNED";

        borrowRecordMapper.updateStatus(recordId, newStatus, now);
        bookMapper.incrAvailableCopies(record.getBookId());

        if (overdue) {
            log.warn("还书超期: recordId={}, readerId={}, dueTime={}",
                    recordId, record.getReaderId(), record.getDueTime());
        } else {
            log.info("还书成功: recordId={}, readerId={}", recordId, record.getReaderId());
        }

        // 还书后异步触发冻结检查（事务外执行，避免事务内远程/事件调用）
        record.setStatus(newStatus);
        record.setReturnTime(now);
        eventPublisher.publishEvent(new ReturnedEvent(this, record.getReaderId()));

        return record;
    }

    /** 还书完成事件，由 ReaderService 监听并判断是否冻结（解耦事务边界）。 */
    public static class ReturnedEvent extends org.springframework.context.ApplicationEvent {
        private final Long readerId;

        public ReturnedEvent(Object source, Long readerId) {
            super(source);
            this.readerId = readerId;
        }

        public Long getReaderId() { return readerId; }
    }
}
