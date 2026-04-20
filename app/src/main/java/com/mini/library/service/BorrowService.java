package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.BookDO;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.domain.ReaderDO;
import com.mini.library.mapper.BookMapper;
import com.mini.library.mapper.BorrowRecordMapper;
import com.mini.library.mapper.ReaderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 借书服务（对应 CASESPEC §4 UC-01 / GOOD-01）。
 *
 * 业务规则：
 *   1. 读者状态必须是 ACTIVE，否则抛 LIB_READER_NOT_ACTIVE
 *   2. 图书 available_copies > 0，否则抛 LIB_BOOK_OUT_OF_STOCK
 *   3. 原子扣减库存（CAS），生成 BORROWED 记录，due_time = now + 30 天
 */
@Service
public class BorrowService {

    private static final Logger log = LoggerFactory.getLogger(BorrowService.class);

    private static final int DUE_DAYS = 30;

    private final ReaderMapper       readerMapper;
    private final BookMapper         bookMapper;
    private final BorrowRecordMapper borrowRecordMapper;

    public BorrowService(ReaderMapper readerMapper,
                         BookMapper bookMapper,
                         BorrowRecordMapper borrowRecordMapper) {
        this.readerMapper       = readerMapper;
        this.bookMapper         = bookMapper;
        this.borrowRecordMapper = borrowRecordMapper;
    }

    /**
     * 借书（CASESPEC §4 UC-01）。
     *
     * @param readerId 读者 ID
     * @param bookId   图书 ID
     * @return 生成的借阅记录
     */
    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordDO borrow(Long readerId, Long bookId) {
        // 1. 校验读者
        ReaderDO reader = readerMapper.selectById(readerId);
        if (reader == null) {
            throw new BizException(ResultCode.LIB_READER_NOT_FOUND);
        }
        if (!"ACTIVE".equals(reader.getStatus())) {
            log.warn("借书拒绝：读者已冻结, readerId={}", readerId);
            throw new BizException(ResultCode.LIB_READER_NOT_ACTIVE);
        }

        // 2. 校验图书
        BookDO book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BizException(ResultCode.LIB_BOOK_NOT_FOUND);
        }
        if (book.getAvailableCopies() <= 0) {
            log.warn("借书拒绝：库存不足, bookId={}", bookId);
            throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);
        }

        // 3. 原子扣减库存（CAS 防并发超卖）
        int affected = bookMapper.decrAvailableCopies(bookId);
        if (affected == 0) {
            // 并发场景：检查后被抢空
            log.warn("借书拒绝：CAS 扣减失败（并发库存不足）, bookId={}", bookId);
            throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);
        }

        // 4. 生成借阅记录
        LocalDateTime now = LocalDateTime.now();
        BorrowRecordDO record = new BorrowRecordDO();
        record.setBookId(bookId);
        record.setReaderId(readerId);
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(DUE_DAYS));
        record.setStatus("BORROWED");
        borrowRecordMapper.insert(record);

        log.info("借书成功: readerId={}, bookId={}, recordId={}, dueTime={}",
                readerId, bookId, record.getId(), record.getDueTime());
        return record;
    }
}
