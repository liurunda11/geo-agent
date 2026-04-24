package com.geo.agent.common;

/**
 * 标准响应码枚举。
 *
 * 职责：
 * - 统一定义系统可识别的响应状态。
 * 输入：
 * - 业务与异常处理模块引用的错误语义。
 * 输出：
 * - 稳定的 code/defaultMessage 对。
 * 边界：
 * - 不承载业务细节，仅提供通用状态码。
 */
public enum ResultCode {
    SUCCESS(0, "success"),
    BAD_REQUEST(400, "bad request"),
    CONFLICT(409, "conflict"),
    NOT_FOUND(404, "not found"),
    INTERNAL_ERROR(500, "internal server error");

    private final int code;
    private final String defaultMessage;

    ResultCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
