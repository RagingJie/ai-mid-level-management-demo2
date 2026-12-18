package com.example.aiplatform.rag.application;

import com.example.aiplatform.common.security.SensitiveDataMasker;
import com.example.aiplatform.common.security.SensitiveWordValidator;
import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.rag.api.dto.RagQueryRequest;
import com.example.aiplatform.rag.api.dto.SearchHit;
import com.example.aiplatform.rag.domain.KnowledgeChunk;
import com.example.aiplatform.rag.store.InMemoryKnowledgeStore;
import com.example.aiplatform.rag.text.LocalEmbeddingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * 基于余弦相似度的本地检索服务。
 */
@Service
public class RetrievalService {

    /** 检索日志记录器，不记录原始问题。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(RetrievalService.class);

    /** 内存知识库。 */
    private final InMemoryKnowledgeStore knowledgeStore;

    /** 本地向量化服务。 */
    private final LocalEmbeddingService embeddingService;

    /** 问题敏感词校验器。 */
    private final SensitiveWordValidator sensitiveWordValidator;

    /** 检索配置。 */
    private final RagProperties.Retrieval properties;

    /**
     * 注入检索所需组件。
     *
     * @param knowledgeStore 内存知识库
     * @param embeddingService 本地向量化服务
     * @param sensitiveWordValidator 敏感词校验器
     * @param ragProperties 应用配置
     */
    public RetrievalService(InMemoryKnowledgeStore knowledgeStore,
                            LocalEmbeddingService embeddingService,
                            SensitiveWordValidator sensitiveWordValidator,
                            RagProperties ragProperties) {
        this.knowledgeStore = knowledgeStore;
        this.embeddingService = embeddingService;
        this.sensitiveWordValidator = sensitiveWordValidator;
        this.properties = ragProperties.retrieval();
    }

    /**
     * 召回达到阈值且相似度最高的切片，返回内容已经脱敏。
     *
     * @param request 检索请求
     * @return 按相似度降序排列的结果
     */
    public List<SearchHit> search(RagQueryRequest request) {
        sensitiveWordValidator.validate(request.question());
        int topK = request.topK() == null ? properties.topK() : request.topK();
        double[] queryVector = embeddingService.embed(request.question());
        List<KnowledgeChunk> candidates = knowledgeStore.findAllChunks();
        List<SearchHit> hits = candidates.stream()
                .map(chunk -> toSearchHit(chunk, queryVector))
                .filter(hit -> hit.score() >= properties.minScore())
                .sorted(Comparator.comparingDouble(SearchHit::score).reversed()
                        .thenComparing(SearchHit::chunkId))
                .limit(topK)
                .toList();
        LOGGER.debug("知识检索完成，candidateCount={}, hitCount={}, topK={}",
                candidates.size(), hits.size(), topK);
        return hits;
    }

    /**
     * 计算切片分数并转换脱敏检索结果。
     *
     * @param chunk 知识切片
     * @param queryVector 查询向量
     * @return 检索结果
     */
    private SearchHit toSearchHit(com.example.aiplatform.rag.domain.KnowledgeChunk chunk, double[] queryVector) {
        double score = embeddingService.cosine(queryVector, chunk.embedding());
        return new SearchHit(chunk.documentId(), SensitiveDataMasker.mask(chunk.fileName()), chunk.chunkId(),
                SensitiveDataMasker.mask(chunk.content()), score);
    }
}
