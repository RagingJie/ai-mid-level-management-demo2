package com.example.aiplatform.rag.text;

import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.support.TestProperties;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 文本切片器边界测试。
 */
class TextChunkerTest {

    /**
     * 验证长文本被切为多片且单片不超过配置窗口。
     */
    @Test
    void shouldSplitLongTextIntoBoundedChunks() {
        RagProperties defaults = TestProperties.defaults();
        RagProperties.Document document = new RagProperties.Document(
                "./target/test-uploads", DataSize.ofMegabytes(1), 100, 10, List.of("txt", "md"), 100);
        RagProperties properties = new RagProperties(defaults.agent(), defaults.deepseek(), document,
                defaults.retrieval(), defaults.student(), defaults.security(), defaults.logging());
        TextChunker chunker = new TextChunker(properties);
        String content = "这是用于验证切片功能的奖学金制度说明。".repeat(30);

        List<String> chunks = chunker.chunk(content);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allMatch(chunk -> !chunk.isBlank() && chunk.length() <= 100);
    }
}
