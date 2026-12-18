package com.example.aiplatform.common.security;

import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.config.RagProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 在内容进入模型或知识库前执行可配置敏感词校验。
 */
@Component
public class SensitiveWordValidator {

    /** 已清理的敏感词列表。 */
    private final List<String> sensitiveWords;

    /**
     * 从类型安全配置中加载敏感词。
     *
     * @param properties 应用配置
     */
    public SensitiveWordValidator(RagProperties properties) {
        this.sensitiveWords = properties.security().sensitiveWords().stream()
                .filter(word -> word != null && !word.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    /**
     * 检查文本是否包含敏感词；命中时返回统一提示，不泄露原始内容。
     *
     * @param text 待检查文本
     */
    public void validate(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        boolean rejected = sensitiveWords.stream().anyMatch(text::contains);
        if (rejected) {
            throw new BusinessException(40001, HttpStatus.BAD_REQUEST, "输入内容包含敏感词，请修改后重试");
        }
    }
}
