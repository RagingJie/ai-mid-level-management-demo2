package com.example.aiplatform.common.api;

import com.example.aiplatform.common.exception.BusinessException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * 全局异常处理器；@RestControllerAdvice 将常见异常转换为统一 JSON，避免暴露堆栈。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 未处理异常日志记录器。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理带业务错误码的可预期异常。
     *
     * @param exception 业务异常
     * @return 统一错误响应
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(ApiResponse.error(exception.getCode(), exception.getMessage()));
    }

    /**
     * 处理请求体字段校验失败。
     *
     * @param exception 参数校验异常
     * @return 400 错误响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("请求参数校验失败");
        return badRequest(message);
    }

    /**
     * 处理路径变量等方法的约束校验失败。
     *
     * @param exception 约束校验异常
     * @return 400 错误响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        return badRequest("请求参数格式不正确");
    }

    /**
     * 处理缺少上传文件的情况。
     *
     * @param exception 缺少请求部件异常
     * @return 400 错误响应
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingPart(MissingServletRequestPartException exception) {
        return badRequest("请使用 file 字段上传文档");
    }

    /**
     * 处理 Spring  multipart 文件大小限制异常。
     *
     * @param exception 文件过大异常
     * @return 413 错误响应
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleFileTooLarge(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiResponse.error(41301, "上传文件不能超过 1MB"));
    }

    /**
     * 处理无法解析的 JSON 请求。
     *
     * @param exception JSON 读取异常
     * @return 400 错误响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        return badRequest("请求 JSON 格式不正确");
    }

    /**
     * 兜底处理未知异常，只记录异常类型和已脱敏堆栈，不向客户端泄露内部信息。
     *
     * @param exception 未知异常
     * @return 500 错误响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
        LOGGER.error("未处理异常，type={}", exception.getClass().getSimpleName(), exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(50000, "服务暂时不可用，请稍后重试"));
    }

    /**
     * 构造统一的 400 响应。
     *
     * @param message 安全错误说明
     * @return 400 响应实体
     */
    private ResponseEntity<ApiResponse<Void>> badRequest(String message) {
        return ResponseEntity.badRequest().body(ApiResponse.error(40000, message));
    }
}
