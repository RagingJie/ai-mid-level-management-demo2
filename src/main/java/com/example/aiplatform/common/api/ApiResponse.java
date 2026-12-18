package com.example.aiplatform.common.api;

import org.slf4j.MDC;

import java.time.Instant;

/**
 * 统一接口响应。
 *
 * @param code 0 表示成功，其他值表示业务错误码
 * @param message 响应说明
 * @param data 成功时的数据体
 * @param traceId 请求追踪标识
 * @param timestamp 响应时间
 * @param <T> 数据类型
 */
public record ApiResponse<T>(int code, String message, T data, String traceId, Instant timestamp) {

    /**
     * 构造成功响应并关联当前请求的 traceId。
     *
     * @param data 响应数据
     * @param <T> 数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(0, "success", data, currentTraceId(), Instant.now());
    }

    /**
     * 构造失败响应并关联当前请求的 traceId。
     *
     * @param code 业务错误码
     * @param message 可安全展示的错误说明
     * @param <T> 数据类型
     * @return 失败响应
     */
    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null, currentTraceId(), Instant.now());
    }

    /**
     * 读取当前线程的追踪标识，非 Web 测试环境使用固定占位值。
     *
     * @return 当前追踪标识
     */
    private static String currentTraceId() {
        String traceId = MDC.get(TraceIdHolder.TRACE_ID_KEY);
        return traceId == null ? "no-trace" : traceId;
    }

    /**
     * 集中保存追踪标识常量，避免各模块使用不同键名。
     */
    private static final class TraceIdHolder {

        /** MDC 中的追踪标识键。 */
        private static final String TRACE_ID_KEY = "traceId";

        /**
         * 工具内部类不允许实例化。
         */
        private TraceIdHolder() {
        }
    }
}
