package com.example.aiplatform.rag.domain;

import java.time.Instant;
import java.util.List;

/**
 * 知识文档及其切片。
 *
 * @param documentId 文档标识
 * @param fileName 原始文件名
 * @param createdAt 上传时间
 * @param chunks 不可变切片列表
 */
public record KnowledgeDocument(String documentId, String fileName, Instant createdAt, List<KnowledgeChunk> chunks) {

    /**
     * 复制切片列表，防止调用方修改文档内容。
     */
    public KnowledgeDocument {
        chunks = List.copyOf(chunks);
    }

    /**
     * 获取文档切片数量。
     *
     * @return 切片数量
     */
    public int chunkCount() {
        return chunks.size();
    }
}
