package com.mini.library.controller;

import com.mini.library.common.Result;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.service.BorrowService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 借书接口（对应 CASESPEC §4 UC-01）。
 * Controller 只做参数接收与响应包装，禁止直接调用 Mapper，禁止 try-catch 吞异常。
 */
@RestController
@RequestMapping("/api")
@Validated
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    /**
     * POST /api/borrow
     *
     * @param readerId 读者 ID
     * @param bookId   图书 ID
     * @return 借阅记录
     */
    @PostMapping("/borrow")
    public Result<BorrowRecordDO> borrow(
            @RequestParam @NotNull @Positive Long readerId,
            @RequestParam @NotNull @Positive Long bookId) {
        BorrowRecordDO record = borrowService.borrow(readerId, bookId);
        return Result.ok(record);
    }
}
