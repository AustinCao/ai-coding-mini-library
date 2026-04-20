package com.mini.library.controller;

import com.mini.library.common.Result;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.service.ReturnService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 还书接口（CASESPEC §4 UC-02）。 */
@RestController
@RequestMapping("/api")
@Validated
public class ReturnController {

    private final ReturnService returnService;

    public ReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    /** POST /api/return?recordId=xxx */
    @PostMapping("/return")
    public Result<BorrowRecordDO> returnBook(
            @RequestParam @NotNull @Positive Long recordId) {
        return Result.ok(returnService.returnBook(recordId));
    }
}
