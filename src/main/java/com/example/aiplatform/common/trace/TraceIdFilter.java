package com.example.aiplatform.common.trace;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 请求追踪过滤器；@Order 保证它最先执行，为后续日志提供 traceId。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    /** MDC 和响应头共用的追踪标识名称。 */
    public static final String TRACE_ID_KEY = "traceId";

    /** 外部传入追踪标识的允许格式，防止日志注入。 */
    private static final Pattern TRACE_ID_PATTERN = Pattern.compile("[A-Za-z0-9-]{8,64}");

    /** 请求访问日志记录器。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(TraceIdFilter.class);

    /**
     * 为每个请求生成或复用安全追踪标识，并记录不含查询参数的访问日志。
     *
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param filterChain 后续过滤器链
     * @throws ServletException Servlet 处理异常
     * @throws IOException IO 处理异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String traceId = resolveTraceId(request.getHeader("X-Trace-Id"));
        long startedAt = System.nanoTime();
        MDC.put(TRACE_ID_KEY, traceId);
        response.setHeader("X-Trace-Id", traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000;
            LOGGER.info("请求完成，method={}, uri={}, status={}, elapsedMs={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), elapsedMillis);
            MDC.remove(TRACE_ID_KEY);
        }
    }

    /**
     * 校验客户端追踪标识，不合法时生成新的 UUID。
     *
     * @param candidate 客户端传入值
     * @return 可安全写入日志的追踪标识
     */
    private String resolveTraceId(String candidate) {
        if (candidate != null && TRACE_ID_PATTERN.matcher(candidate).matches()) {
            return candidate;
        }
        return UUID.randomUUID().toString();
    }
}
