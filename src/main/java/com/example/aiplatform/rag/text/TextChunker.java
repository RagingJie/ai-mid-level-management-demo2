package com.example.aiplatform.rag.text;

import com.example.aiplatform.config.RagProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 按字符窗口切片，并优先在段落或中文句末标点处断开。
 */
@Component
public class TextChunker {

    /** 单片最大字符数。 */
    private final int chunkSize;

    /** 相邻切片重叠字符数。 */
    private final int chunkOverlap;

    /**
     * 创建切片器并校验窗口与重叠大小关系。
     *
     * @param properties 应用配置
     */
    public TextChunker(RagProperties properties) {
        this.chunkSize = properties.document().chunkSize();
        this.chunkOverlap = properties.document().chunkOverlap();
        if (chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("chunk-overlap 必须小于 chunk-size");
        }
    }

    /**
     * 将文本切为有重叠窗口的非空片段。
     *
     * @param content 原始文本
     * @return 文本切片列表
     */
    public List<String> chunk(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        String normalized = content.replace("\r\n", "\n").replace('\r', '\n').trim();
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + chunkSize, normalized.length());
            if (end < normalized.length()) {
                end = preferredBoundary(normalized, start, end);
            }
            String chunk = normalized.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
            if (end >= normalized.length()) {
                break;
            }
            int nextStart = Math.max(0, end - chunkOverlap);
            start = nextStart > start ? nextStart : end;
        }
        return List.copyOf(chunks);
    }

    /**
     * 在窗口后半段寻找最近的段落或句末边界。
     *
     * @param text 完整文本
     * @param start 窗口起点
     * @param proposedEnd 建议窗口终点
     * @return 实际窗口终点
     */
    private int preferredBoundary(String text, int start, int proposedEnd) {
        int minimumBoundary = start + chunkSize / 2;
        for (int index = proposedEnd - 1; index >= minimumBoundary; index--) {
            char character = text.charAt(index);
            if (character == '\n' || character == '。' || character == '！'
                    || character == '？' || character == ';' || character == '；') {
                return index + 1;
            }
        }
        return proposedEnd;
    }
}
