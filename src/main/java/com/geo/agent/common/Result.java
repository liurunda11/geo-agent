package com.geo.agent.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一接口响应包装。
 *
 * 职责：
 * - 标准化 API 返回结构（code/message/data）。
 * 输入：
 * - 业务返回数据或错误信息。
 * 输出：
 * - 前后端统一消费的响应对象。
 * 边界：
 * - 不处理异常捕获，仅承载结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private int code;
    private String message;
    private T data;

    /**
     * 职责：构造成功响应。
     * 输入：业务 data。
     * 输出：code=SUCCESS 的 Result。
     * 边界：不做数据格式转换。
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDefaultMessage(), data);
    }

    /**
     * 职责：按标准错误码构造失败响应。
     * 输入：ResultCode。
     * 输出：失败 Result。
     * 边界：不覆盖默认错误消息。
     */
    public static <T> Result<T> error(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getDefaultMessage(), null);
    }

    /**
     * 职责：按标准错误码和自定义消息构造失败响应。
     * 输入：ResultCode、message。
     * 输出：失败 Result。
     * 边界：不追加额外错误上下文。
     */
    public static <T> Result<T> error(ResultCode resultCode, String message) {
        return new Result<>(resultCode.getCode(), message, null);
    }

    /**
     * 职责：按标准错误码、自定义消息与扩展数据构造失败响应。
     * 输入：ResultCode、message、data。
     * 输出：带扩展上下文的失败 Result。
     */
    public static <T> Result<T> error(ResultCode resultCode, String message, T data) {
        return new Result<>(resultCode.getCode(), message, data);
    }

    /**
     * 职责：按原始 code/message 构造失败响应。
     * 输入：code、message。
     * 输出：失败 Result。
     * 边界：调用方需自行保证 code 语义一致性。
     */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }
}
