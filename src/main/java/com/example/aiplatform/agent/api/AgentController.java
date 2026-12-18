package com.example.aiplatform.agent.api;

import com.example.aiplatform.agent.api.dto.ChatRequest;
import com.example.aiplatform.agent.api.dto.ChatResponse;
import com.example.aiplatform.agent.application.AgentApplicationService;
import com.example.aiplatform.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通用 Agent 对话接口。
 */
@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {

    /** 通用对话应用服务。 */
    private final AgentApplicationService agentApplicationService;

    /**
     * 注入通用对话应用服务。
     *
     * @param agentApplicationService 对话应用服务
     */
    public AgentController(AgentApplicationService agentApplicationService) {
        this.agentApplicationService = agentApplicationService;
    }

    /**
     * 处理非流式对话请求；@Valid 用于触发请求记录字段校验。
     *
     * @param request 对话请求
     * @return 统一对话响应
     */
    @PostMapping("/chat")
    public ApiResponse<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        return ApiResponse.success(agentApplicationService.chat(request));
    }
}
