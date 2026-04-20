package com.mini.library.common;

/**
 * 业务异常（对应 CASESPEC §5 约束 4）。
 * Service 层遇到业务规则不满足时抛此异常；
 * Controller 层禁止 try-catch 吞掉，由 GlobalExceptionHandler 统一处理。
 */
public class BizException extends RuntimeException {

    private final ResultCode resultCode;

    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    public BizException(ResultCode resultCode, String detail) {
        super(detail);
        this.resultCode = resultCode;
    }

    public ResultCode getResultCode() {
        return resultCode;
    }
}
