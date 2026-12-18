package com.example.aiplatform.rag.text;

import com.example.aiplatform.config.RagProperties;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 本地特征哈希向量化：中文单字与二元词组、英文单词共同构成稀疏特征，再做 L2 归一化。
 */
@Component
public class LocalEmbeddingService {

    /** 提取英文数字单词或单个汉字的规则。 */
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-z0-9]+|[\\u4e00-\\u9fff]");

    /** 本地向量维度。 */
    private final int dimension;

    /**
     * 从配置读取向量维度。
     *
     * @param properties 应用配置
     */
    public LocalEmbeddingService(RagProperties properties) {
        this.dimension = properties.retrieval().vectorDimension();
    }

    /**
     * 将文本转换为固定维度、单位长度的本地向量。
     *
     * @param text 原始文本
     * @return 归一化向量
     */
    public double[] embed(String text) {
        double[] vector = new double[dimension];
        if (text == null || text.isBlank()) {
            return vector;
        }
        Map<String, Double> terms = extractTerms(text);
        for (Map.Entry<String, Double> term : terms.entrySet()) {
            int hash = term.getKey().hashCode();
            int index = (hash & Integer.MAX_VALUE) % dimension;
            double sign = ((hash >>> 16) & 1) == 0 ? 1.0D : -1.0D;
            vector[index] += sign * term.getValue();
        }
        normalize(vector);
        return vector;
    }

    /**
     * 计算两个已归一化向量的余弦相似度。
     *
     * @param left 左侧向量
     * @param right 右侧向量
     * @return 相似度分数
     */
    public double cosine(double[] left, double[] right) {
        if (left.length != right.length) {
            throw new IllegalArgumentException("向量维度必须一致");
        }
        double similarity = 0.0D;
        for (int index = 0; index < left.length; index++) {
            similarity += left[index] * right[index];
        }
        return similarity;
    }

    /**
     * 提取加权词项；中文二元词组权重高于单字，降低单字造成的误召回。
     *
     * @param text 原始文本
     * @return 词项到权重的映射
     */
    private Map<String, Double> extractTerms(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        Matcher matcher = TOKEN_PATTERN.matcher(normalized);
        Map<String, Double> terms = new HashMap<>();
        String previousChinese = null;
        while (matcher.find()) {
            String token = matcher.group();
            if (isChineseCharacter(token)) {
                addTerm(terms, "c:" + token, 0.15D);
                if (previousChinese != null) {
                    addTerm(terms, "b:" + previousChinese + token, 1.0D);
                }
                previousChinese = token;
            } else {
                addTerm(terms, "w:" + token, 1.0D);
                previousChinese = null;
            }
        }
        return terms;
    }

    /**
     * 判断词项是否为单个汉字。
     *
     * @param token 词项
     * @return 是汉字时返回 true
     */
    private boolean isChineseCharacter(String token) {
        return token.codePointCount(0, token.length()) == 1
                && Character.UnicodeScript.of(token.codePointAt(0)) == Character.UnicodeScript.HAN;
    }

    /**
     * 累加词项权重。
     *
     * @param terms 词项映射
     * @param term 词项
     * @param weight 本次权重
     */
    private void addTerm(Map<String, Double> terms, String term, double weight) {
        terms.merge(term, weight, Double::sum);
    }

    /**
     * 对向量执行 L2 归一化。
     *
     * @param vector 待归一化向量
     */
    private void normalize(double[] vector) {
        double squaredLength = 0.0D;
        for (double value : vector) {
            squaredLength += value * value;
        }
        if (squaredLength == 0.0D) {
            return;
        }
        double length = Math.sqrt(squaredLength);
        for (int index = 0; index < vector.length; index++) {
            vector[index] = vector[index] / length;
        }
    }
}
