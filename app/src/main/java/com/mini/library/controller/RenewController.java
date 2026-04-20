package com.mini.library.controller;

import com.mini.library.common.Result;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.service.RenewService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 续借接口（CASESPEC §4 UC-03）。 */
@RestController
@RequestMapping("/api")
@Validated
public class RenewController {

    private final RenewService renewService;

    public RenewController(RenewService renewService) {
        this.renewService = renewService;
    }

    /** POST /api/renew?recordId=xxx */
    @PostMapping("/renew")
    public Result<BorrowRecordDO> renew(
            @RequestParam @NotNull @Positive Long recordId) {
        return Result.ok(renewService.renew(recordId));
    }
}
