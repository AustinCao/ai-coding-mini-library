package com.mini.library.common;

/**
 * 统一 HTTP 响应体（对应 CASESPEC §5 约束 3）。
 * 所有 Controller 方法必须返回此类型。
 *
 * <pre>
 * 成功：{"success": true,  "code": "0",           "message": "ok",   "data": {...}}
 * 失败：{"success": false, "code": "LIB_XXX_YYY", "message": "...",  "data": null}
 * </pre>
 */
public class Result<T> {

    private final boolean success;
    private final String  code;
    private final String  message;
    private final T       data;

    private Result(boolean success, String code, String message, T data) {
        this.success = success;
        this.code    = code;
        this.message = message;
        this.data    = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(true, ResultCode.SUCCESS.getCode(), "ok", data);
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(false, resultCode.getCode(), resultCode.getMessage(), null);
    }

    public static <T> Result<T> fail(ResultCode resultCode, String detail) {
        return new Result<>(false, resultCode.getCode(), detail, null);
    }

    public boolean isSuccess() { return success; }
    public String  getCode()   { return code;    }
    public String  getMessage(){ return message; }
    public T       getData()   { return data;    }
}
