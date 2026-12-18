package com.example.aiplatform.rag.domain;

/**
 * 已向量化的知识切片，向量数组通过防御性复制保护内部状态。
 */
public final class KnowledgeChunk {

    /** 切片唯一标识。 */
    private final String chunkId;

    /** 所属文档标识。 */
    private final String documentId;

    /** 原始文件名。 */
    private final String fileName;

    /** 切片正文。 */
    private final String content;

    /** 本地特征向量。 */
    private final double[] embedding;

    /**
     * 创建知识切片。
     *
     * @param chunkId 切片标识
     * @param documentId 文档标识
     * @param fileName 原始文件名
     * @param content 切片正文
     * @param embedding 切片向量
     */
    public KnowledgeChunk(String chunkId, String documentId, String fileName, String content, double[] embedding) {
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.fileName = fileName;
        this.content = content;
        this.embedding = embedding.clone();
    }

    /**
     * 获取切片标识。
     *
     * @return 切片标识
     */
    public String chunkId() {
        return chunkId;
    }

    /**
     * 获取文档标识。
     *
     * @return 文档标识
     */
    public String documentId() {
        return documentId;
    }

    /**
     * 获取原始文件名。
     *
     * @return 原始文件名
     */
    public String fileName() {
        return fileName;
    }

    /**
     * 获取切片正文。
     *
     * @return 切片正文
     */
    public String content() {
        return content;
    }

    /**
     * 获取向量的防御性副本。
     *
     * @return 切片向量副本
     */
    public double[] embedding() {
        return embedding.clone();
    }
}
