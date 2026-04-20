package com.mini.library.common;

/**
 * 业务错误码枚举。
 * 新增错误码在此追加，格式：LIB_<模块>_<描述>。
 */
public enum ResultCode {

    // ─── 通用 ────────────────────────────────────────────────────────────────
    SUCCESS("0", "成功"),
    SYSTEM_ERROR("SYS_ERROR", "系统内部错误"),
    PARAM_INVALID("PARAM_INVALID", "请求参数非法"),

    // ─── 图书 ────────────────────────────────────────────────────────────────
    LIB_BOOK_NOT_FOUND("LIB_BOOK_NOT_FOUND", "图书不存在"),
    LIB_BOOK_OUT_OF_STOCK("LIB_BOOK_OUT_OF_STOCK", "图书无可借册数"),
    LIB_BOOK_OFF_SHELF("LIB_BOOK_OFF_SHELF", "图书已下架"),

    // ─── 读者 ────────────────────────────────────────────────────────────────
    LIB_READER_NOT_FOUND("LIB_READER_NOT_FOUND", "读者不存在"),
    LIB_READER_NOT_ACTIVE("LIB_READER_NOT_ACTIVE", "读者账户已冻结，不允许借书"),

    // ─── 借阅记录 ────────────────────────────────────────────────────────────
    LIB_RECORD_NOT_FOUND("LIB_RECORD_NOT_FOUND", "借阅记录不存在"),
    LIB_RECORD_ALREADY_RETURNED("LIB_RECORD_ALREADY_RETURNED", "该书已归还"),
    LIB_RENEW_NOT_ALLOWED("LIB_RENEW_NOT_ALLOWED", "续借条件不满足（已超期或已续借过一次）");

    private final String code;
    private final String message;

    ResultCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
