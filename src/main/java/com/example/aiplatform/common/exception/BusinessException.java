package com.example.aiplatform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 带稳定业务错误码和 HTTP 状态的可预期异常。
 */
public class BusinessException extends RuntimeException {

    /** 对外业务错误码。 */
    private final int code;

    /** 对外 HTTP 状态。 */
    private final HttpStatus status;

    /**
     * 创建业务异常。
     *
     * @param code 业务错误码
     * @param status HTTP 状态
     * @param message 可安全展示给调用方的信息
     */
    public BusinessException(int code, HttpStatus status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }

    /**
     * 获取业务错误码。
     *
     * @return 业务错误码
     */
    public int getCode() {
        return code;
    }

    /**
     * 获取 HTTP 状态。
     *
     * @return HTTP 状态
     */
    public HttpStatus getStatus() {
        return status;
    }
}
