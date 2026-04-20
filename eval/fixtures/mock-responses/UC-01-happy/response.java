// ── BorrowController.java ────────────────────────────────────────────────────
// 【mock 说明】此文件是 Claude Sonnet 4.5 真实输出的拟真回放（P0 演示用）。
// 对应书第十一章 §11.4 "Sonnet 4.5 首版合规输出"，合规率代表值 88%。
// 真实跑评测时请将 LLM_PROVIDER 切到 openai_compatible 并配置 API Key。

package com.mini.library.controller;

import com.mini.library.common.Result;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.service.BorrowService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Validated
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping("/borrow")
    public Result<BorrowRecordDO> borrow(
            @RequestParam @NotNull @Positive Long readerId,
            @RequestParam @NotNull @Positive Long bookId) {
        return Result.ok(borrowService.borrow(readerId, bookId));
    }
}

// ── BorrowService.java ───────────────────────────────────────────────────────
package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.*;
import com.mini.library.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class BorrowService {

    private static final Logger log = LoggerFactory.getLogger(BorrowService.class);

    private final ReaderMapper readerMapper;
    private final BookMapper bookMapper;
    private final BorrowRecordMapper borrowRecordMapper;

    public BorrowService(ReaderMapper readerMapper, BookMapper bookMapper,
                         BorrowRecordMapper borrowRecordMapper) {
        this.readerMapper = readerMapper;
        this.bookMapper = bookMapper;
        this.borrowRecordMapper = borrowRecordMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordDO borrow(Long readerId, Long bookId) {
        ReaderDO reader = readerMapper.selectById(readerId);
        if (reader == null) {
            throw new BizException(ResultCode.LIB_READER_NOT_FOUND);
        }
        if (!"ACTIVE".equals(reader.getStatus())) {
            log.warn("借书拒绝：读者已冻结, readerId={}", readerId);
            throw new BizException(ResultCode.LIB_READER_NOT_ACTIVE);
        }

        BookDO book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BizException(ResultCode.LIB_BOOK_NOT_FOUND);
        }
        if (book.getAvailableCopies() <= 0) {
            throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);
        }

        int affected = bookMapper.decrAvailableCopies(bookId);
        if (affected == 0) {
            throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);
        }

        LocalDateTime now = LocalDateTime.now();
        BorrowRecordDO record = new BorrowRecordDO();
        record.setBookId(bookId);
        record.setReaderId(readerId);
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(30));
        record.setStatus("BORROWED");
        borrowRecordMapper.insert(record);

        log.info("借书成功: readerId={}, bookId={}, recordId={}", readerId, bookId, record.getId());
        return record;
    }
}

// ── BorrowServiceTest.java ───────────────────────────────────────────────────
// 【mock 说明】此测试框架与仓库 app/ 内的实际测试保持一致，
// 代表 Sonnet 4.5 在"带完整 6 段 Context"后生成的测试骨架质量（覆盖率 88%）。
