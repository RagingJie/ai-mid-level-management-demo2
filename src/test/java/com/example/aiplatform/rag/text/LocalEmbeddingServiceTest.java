package com.example.aiplatform.rag.text;

import com.example.aiplatform.support.TestProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * 本地向量化与相似度测试。
 */
class LocalEmbeddingServiceTest {

    /** 被测本地向量化服务。 */
    private final LocalEmbeddingService embeddingService = new LocalEmbeddingService(TestProperties.defaults());

    /**
     * 验证语义相关的关键词重合文本比无关文本获得更高分。
     */
    @Test
    void shouldRankRelatedChineseTextHigher() {
        double[] query = embeddingService.embed("奖学金申请条件是什么");
        double[] related = embeddingService.embed("奖学金申请条件包括成绩优秀和家庭经济困难认定。");
        double[] unrelated = embeddingService.embed("食堂午餐供应时间为十一点。");

        double relatedScore = embeddingService.cosine(query, related);
        double unrelatedScore = embeddingService.cosine(query, unrelated);

        assertThat(relatedScore).isGreaterThan(unrelatedScore);
        assertThat(relatedScore).isGreaterThan(0.08D);
    }

    /**
     * 验证相同文本的归一化向量相似度接近 1。
     */
    @Test
    void shouldNormalizeVectors() {
        double[] vector = embeddingService.embed("相同文本");

        assertThat(embeddingService.cosine(vector, vector)).isCloseTo(1.0D, within(0.000001D));
    }
}
