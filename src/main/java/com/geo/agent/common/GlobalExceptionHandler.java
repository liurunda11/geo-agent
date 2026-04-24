package com.geo.agent.common;

import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
/**
 * 全局异常处理器。
 *
 * 职责：
 * - 将不同异常统一转换为 Result 响应。
 * 输入：
 * - Spring MVC 运行期抛出的校验异常与系统异常。
 * 输出：
 * - 标准错误响应和可观测日志。
 * 边界：
 * - 不执行重试与降级，仅做异常映射。
 */
public class GlobalExceptionHandler {

    /**
     * 职责：处理 @Valid 参数校验失败异常。
     * 输入：MethodArgumentNotValidException。
     * 输出：400 + BAD_REQUEST。
     * 边界：仅聚合字段错误信息，不返回堆栈。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldMessage)
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(Result.error(ResultCode.BAD_REQUEST, message));
    }

    /**
     * 职责：处理方法级约束异常。
     * 输入：ConstraintViolationException。
     * 输出：400 + BAD_REQUEST。
     * 边界：直接透传异常消息。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraintViolation(ConstraintViolationException ex) {
        return ResponseEntity.badRequest().body(Result.error(ResultCode.BAD_REQUEST, ex.getMessage()));
    }

    /**
     * 职责：处理兜底异常。
     * 输入：Exception。
     * 输出：500 + INTERNAL_ERROR。
     * 边界：详细堆栈仅写日志不返回客户端。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.internalServerError().body(Result.error(ResultCode.INTERNAL_ERROR));
    }

    private String toFieldMessage(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }
}
