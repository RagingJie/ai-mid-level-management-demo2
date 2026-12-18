package com.example.aiplatform.rag.store;

import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.rag.domain.KnowledgeChunk;
import com.example.aiplatform.rag.domain.KnowledgeDocument;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单机内存知识库；重启后索引丢失，文档数量受配置上限保护。
 */
@Repository
public class InMemoryKnowledgeStore {

    /** 文档标识到文档聚合的线程安全索引。 */
    private final Map<String, KnowledgeDocument> documents = new ConcurrentHashMap<>();

    /** 允许保存的最大文档数量。 */
    private final int maxDocumentCount;

    /**
     * 从配置读取内存知识库容量。
     *
     * @param properties 应用配置
     */
    public InMemoryKnowledgeStore(RagProperties properties) {
        this.maxDocumentCount = properties.document().maxDocumentCount();
    }

    /**
     * 原子保存新文档，避免并发上传突破容量限制。
     *
     * @param document 完整文档聚合
     */
    public synchronized void save(KnowledgeDocument document) {
        if (!documents.containsKey(document.documentId()) && documents.size() >= maxDocumentCount) {
            throw new BusinessException(50303, HttpStatus.SERVICE_UNAVAILABLE,
                    "演示知识库已满，请重启应用清空索引或调整容量配置");
        }
        documents.put(document.documentId(), document);
    }

    /**
     * 获取全部切片的快照，用于单机型相似度计算。
     *
     * @return 切片快照
     */
    public List<KnowledgeChunk> findAllChunks() {
        return documents.values().stream()
                .flatMap(document -> document.chunks().stream())
                .toList();
    }

    /**
     * 获取当前文档数量。
     *
     * @return 文档数量
     */
    public int count() {
        return documents.size();
    }
}
