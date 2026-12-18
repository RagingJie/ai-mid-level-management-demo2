package com.example.aiplatform.rag.application;

import com.example.aiplatform.common.exception.BusinessException;
import com.example.aiplatform.common.security.SensitiveDataMasker;
import com.example.aiplatform.common.security.SensitiveWordValidator;
import com.example.aiplatform.config.RagProperties;
import com.example.aiplatform.rag.api.dto.DocumentUploadResponse;
import com.example.aiplatform.rag.domain.KnowledgeChunk;
import com.example.aiplatform.rag.domain.KnowledgeDocument;
import com.example.aiplatform.rag.store.InMemoryKnowledgeStore;
import com.example.aiplatform.rag.text.LocalEmbeddingService;
import com.example.aiplatform.rag.text.TextChunker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 文档上传应用服务，串联格式校验、敏感词过滤、切片、向量化和索引保存。
 */
@Service
public class DocumentService {

    /** 文档处理日志记录器，不记录文档正文。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentService.class);

    /** 内存知识库。 */
    private final InMemoryKnowledgeStore knowledgeStore;

    /** 文本切片器。 */
    private final TextChunker textChunker;

    /** 本地向量化服务。 */
    private final LocalEmbeddingService embeddingService;

    /** 上传内容敏感词校验器。 */
    private final SensitiveWordValidator sensitiveWordValidator;

    /** 文档配置。 */
    private final RagProperties.Document properties;

    /**
     * 注入文档处理所需组件。
     *
     * @param knowledgeStore 内存知识库
     * @param textChunker 文本切片器
     * @param embeddingService 本地向量化服务
     * @param sensitiveWordValidator 敏感词校验器
     * @param ragProperties 应用配置
     */
    public DocumentService(InMemoryKnowledgeStore knowledgeStore,
                           TextChunker textChunker,
                           LocalEmbeddingService embeddingService,
                           SensitiveWordValidator sensitiveWordValidator,
                           RagProperties ragProperties) {
        this.knowledgeStore = knowledgeStore;
        this.textChunker = textChunker;
        this.embeddingService = embeddingService;
        this.sensitiveWordValidator = sensitiveWordValidator;
        this.properties = ragProperties.document();
    }

    /**
     * 保存并索引 TXT 或 Markdown 文档。
     *
     * @param file 上传文件
     * @return 文档标识和切片统计
     */
    public DocumentUploadResponse upload(MultipartFile file) {
        validateFile(file);
        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "unknown" : file.getOriginalFilename());
        String extension = extensionOf(originalFilename);
        try {
            byte[] bytes = file.getBytes();
            String content = new String(bytes, StandardCharsets.UTF_8);
            sensitiveWordValidator.validate(content);
            List<String> texts = textChunker.chunk(content);
            if (texts.isEmpty()) {
                throw new BusinessException(40003, HttpStatus.BAD_REQUEST, "文档没有可索引的文本内容");
            }
            String documentId = UUID.randomUUID().toString();
            List<KnowledgeChunk> chunks = vectorizeChunks(documentId, originalFilename, texts);
            KnowledgeDocument document = new KnowledgeDocument(
                    documentId, originalFilename, Instant.now(), chunks);
            Path target = resolveTarget(documentId, extension);
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            try {
                knowledgeStore.save(document);
            } catch (RuntimeException exception) {
                deleteIncompleteFile(target, documentId);
                throw exception;
            }
            LOGGER.info("文档索引成功，documentId={}, chunkCount={}", documentId, document.chunkCount());
            return new DocumentUploadResponse(documentId, SensitiveDataMasker.mask(originalFilename),
                    document.chunkCount());
        } catch (IOException exception) {
            throw new BusinessException(50010, HttpStatus.INTERNAL_SERVER_ERROR, "文档读取或保存失败");
        }
    }

    /**
     * 校验上传文件非空、大小和扩展名。
     *
     * @param file 上传文件
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(40002, HttpStatus.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > properties.maxFileSize().toBytes()) {
            throw new BusinessException(41301, HttpStatus.PAYLOAD_TOO_LARGE, "上传文件不能超过 1MB");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = extensionOf(filename);
        if (!properties.allowedExtensions().contains(extension)) {
            throw new BusinessException(41501, HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "仅支持 TXT 和 Markdown 文件");
        }
    }

    /**
     * 将文本切片转换为带本地向量的知识切片。
     *
     * @param documentId 文档标识
     * @param fileName 原始文件名
     * @param texts 文本切片
     * @return 知识切片列表
     */
    private List<KnowledgeChunk> vectorizeChunks(String documentId, String fileName, List<String> texts) {
        List<KnowledgeChunk> chunks = new ArrayList<>();
        for (int index = 0; index < texts.size(); index++) {
            String text = texts.get(index);
            String chunkId = documentId + "-" + (index + 1);
            chunks.add(new KnowledgeChunk(chunkId, documentId, fileName, text, embeddingService.embed(text)));
        }
        return chunks;
    }

    /**
     * 提取小写扩展名，无扩展名时返回空字符串。
     *
     * @param filename 文件名
     * @return 小写扩展名
     */
    private String extensionOf(String filename) {
        int separator = filename.lastIndexOf('.');
        if (separator < 0 || separator == filename.length() - 1) {
            return "";
        }
        return filename.substring(separator + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 使用随机文档标识生成存储路径，防止原始文件名造成路径穿越。
     *
     * @param documentId 文档标识
     * @param extension 已校验扩展名
     * @return 规范化目标路径
     */
    private Path resolveTarget(String documentId, String extension) {
        Path root = Path.of(properties.uploadDir()).toAbsolutePath().normalize();
        Path target = root.resolve(documentId + "." + extension).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(40004, HttpStatus.BAD_REQUEST, "文档存储路径不合法");
        }
        return target;
    }

    /**
     * 索引失败时清理本次新生成的孤立文件。
     *
     * @param target 目标文件
     * @param documentId 文档标识
     */
    private void deleteIncompleteFile(Path target, String documentId) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            LOGGER.warn("孤立上传文件清理失败，documentId={}", documentId);
        }
    }
}
