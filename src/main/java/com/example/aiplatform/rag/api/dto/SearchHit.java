package com.example.aiplatform.rag.api.dto;

/**
 * 一条已脱敏的知识召回结果。
 *
 * @param documentId 文档标识
 * @param fileName 文件名
 * @param chunkId 切片标识
 * @param content 切片正文
 * @param score 余弦相似度
 */
public record SearchHit(String documentId, String fileName, String chunkId, String content, double score) {
}
