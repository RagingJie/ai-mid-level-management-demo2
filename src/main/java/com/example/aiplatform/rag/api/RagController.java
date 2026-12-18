package com.example.aiplatform.rag.api;

import com.example.aiplatform.common.api.ApiResponse;
import com.example.aiplatform.rag.api.dto.DocumentUploadResponse;
import com.example.aiplatform.rag.api.dto.RagQueryRequest;
import com.example.aiplatform.rag.api.dto.RagQueryResponse;
import com.example.aiplatform.rag.api.dto.SearchHit;
import com.example.aiplatform.rag.application.DocumentService;
import com.example.aiplatform.rag.application.RagApplicationService;
import com.example.aiplatform.rag.application.RetrievalService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档上传、知识检索和 RAG 问答接口。
 */
@RestController
@RequestMapping("/api/v1/rag")
public class RagController {

    /** 文档上传应用服务。 */
    private final DocumentService documentService;

    /** 本地检索服务。 */
    private final RetrievalService retrievalService;

    /** RAG 问答应用服务。 */
    private final RagApplicationService ragApplicationService;

    /**
     * 注入 RAG 相关应用服务。
     *
     * @param documentService 文档服务
     * @param retrievalService 检索服务
     * @param ragApplicationService RAG 问答服务
     */
    public RagController(DocumentService documentService,
                         RetrievalService retrievalService,
                         RagApplicationService ragApplicationService) {
        this.documentService = documentService;
        this.retrievalService = retrievalService;
        this.ragApplicationService = ragApplicationService;
    }

    /**
     * 上传并索引文档；@RequestPart 将 multipart 的 file 部件绑定为上传文件。
     *
     * @param file TXT 或 Markdown 文件
     * @return 文档索引结果
     */
    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<DocumentUploadResponse> upload(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success(documentService.upload(file));
    }

    /**
     * 仅执行本地检索，便于无 API Key 时验证召回效果。
     *
     * @param request 检索请求
     * @return 知识切片列表
     */
    @PostMapping("/search")
    public ApiResponse<List<SearchHit>> search(@Valid @RequestBody RagQueryRequest request) {
        return ApiResponse.success(retrievalService.search(request));
    }

    /**
     * 执行检索增强问答并返回溯源切片。
     *
     * @param request 问答请求
     * @return RAG 回答
     */
    @PostMapping("/query")
    public ApiResponse<RagQueryResponse> query(@Valid @RequestBody RagQueryRequest request) {
        return ApiResponse.success(ragApplicationService.ask(request));
    }
}
