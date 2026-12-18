package com.example.aiplatform.rag.api.dto;

/**
 * 文档上传响应。
 *
 * @param documentId 文档标识
 * @param fileName 原始文件名
 * @param chunkCount 切片数量
 */
public record DocumentUploadResponse(String documentId, String fileName, int chunkCount) {
}
