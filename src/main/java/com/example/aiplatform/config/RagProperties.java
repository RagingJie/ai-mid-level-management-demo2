package com.example.aiplatform.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DataSizeUnit;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

import static org.springframework.util.unit.DataUnit.BYTES;

/**
 * rag 前缀下的全部类型安全配置；记录类型通过构造器绑定，避免在业务代码中散落 @Value。
 *
 * @param agent 智能体通用配置
 * @param deepseek DeepSeek 适配器配置
 * @param document 文档解析与切片配置
 * @param retrieval 向量检索配置
 * @param student 学生数据配置
 * @param security 内容安全配置
 * @param logging 日志目录配置
 */
@Validated
@ConfigurationProperties(prefix = "rag")
public record RagProperties(
        @Valid Agent agent,
        @Valid DeepSeek deepseek,
        @Valid Document document,
        @Valid Retrieval retrieval,
        @Valid Student student,
        @Valid Security security,
        @Valid Logging logging) {

    /**
     * 为缺失的配置组提供开发环境默认值。
     */
    public RagProperties {
        agent = agent == null ? new Agent(null, null) : agent;
        deepseek = deepseek == null ? new DeepSeek(null, null, null, null, null, null, null) : deepseek;
        document = document == null ? new Document(null, null, null, null, null, null) : document;
        retrieval = retrieval == null ? new Retrieval(null, null, null, null) : retrieval;
        student = student == null ? new Student(null) : student;
        security = security == null ? new Security(null) : security;
        logging = logging == null ? new Logging(null) : logging;
    }

    /**
     * 智能体通用配置。
     *
     * @param provider 当前适配器名称
     * @param defaultSystemPrompt 默认系统提示词
     */
    public record Agent(@NotBlank String provider, @NotBlank String defaultSystemPrompt) {

        /**
         * 设置默认模型提供方和系统提示词。
         */
        public Agent {
            provider = provider == null ? "deepseek" : provider;
            defaultSystemPrompt = defaultSystemPrompt == null
                    ? "你是简洁、可靠的 AI 助手；不知道答案时应明确说明，不得编造事实。"
                    : defaultSystemPrompt;
        }
    }

    /**
     * DeepSeek 官方兼容接口配置。
     *
     * @param baseUrl 接口根地址
     * @param apiKey 从环境变量注入的密钥
     * @param model 对话模型名称
     * @param connectTimeout 连接超时时间
     * @param readTimeout 读取超时时间
     * @param maxTokens 最大输出令牌数
     * @param temperature 输出随机性参数
     */
    public record DeepSeek(
            @NotBlank String baseUrl,
            String apiKey,
            @NotBlank String model,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout,
            @Min(1) Integer maxTokens,
            @DecimalMin("0.0") Double temperature) {

        /**
         * 设置 DeepSeek 开发环境默认值，密钥默认保持为空。
         */
        public DeepSeek {
            baseUrl = baseUrl == null ? "https://api.deepseek.com" : baseUrl;
            apiKey = apiKey == null ? "" : apiKey;
            model = model == null ? "deepseek-flash" : model;
            connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
            readTimeout = readTimeout == null ? Duration.ofSeconds(60) : readTimeout;
            maxTokens = maxTokens == null || maxTokens == 0 ? 1024 : maxTokens;
            temperature = temperature == null ? 0.2D : temperature;
        }
    }

    /**
     * 文档上传与切片配置。
     *
     * @param uploadDir 原始文件保存目录
     * @param maxFileSize 单文件大小上限
     * @param chunkSize 单片最大字符数
     * @param chunkOverlap 相邻切片重叠字符数
     * @param allowedExtensions 允许的文件扩展名
     * @param maxDocumentCount 内存知识库最大文档数
     */
    public record Document(
            @NotBlank String uploadDir,
            @NotNull @DataSizeUnit(BYTES) DataSize maxFileSize,
            @Min(100) Integer chunkSize,
            @Min(0) Integer chunkOverlap,
            @NotNull List<String> allowedExtensions,
            @Min(1) Integer maxDocumentCount) {

        /**
         * 设置文档处理默认值并复制扩展名列表，避免外部修改。
         */
        public Document {
            uploadDir = uploadDir == null ? "./data/uploads" : uploadDir;
            maxFileSize = maxFileSize == null ? DataSize.ofMegabytes(1) : maxFileSize;
            chunkSize = chunkSize == null || chunkSize == 0 ? 400 : chunkSize;
            chunkOverlap = chunkOverlap == null ? 80 : chunkOverlap;
            allowedExtensions = allowedExtensions == null ? List.of("txt", "md") : List.copyOf(allowedExtensions);
            maxDocumentCount = maxDocumentCount == null || maxDocumentCount == 0 ? 100 : maxDocumentCount;
        }
    }

    /**
     * 本地向量检索配置。
     *
     * @param topK 默认召回数量
     * @param minScore 最低相似度阈值
     * @param vectorDimension 向量维度
     * @param maxContextChars 发给模型的最大上下文字符数
     */
    public record Retrieval(
            @Min(1) Integer topK,
            @DecimalMin("0.0") Double minScore,
            @Min(32) Integer vectorDimension,
            @Min(200) Integer maxContextChars) {

        /**
         * 设置检索默认值。
         */
        public Retrieval {
            topK = topK == null || topK == 0 ? 3 : topK;
            minScore = minScore == null ? 0.08D : minScore;
            vectorDimension = vectorDimension == null || vectorDimension == 0 ? 256 : vectorDimension;
            maxContextChars = maxContextChars == null || maxContextChars == 0 ? 4000 : maxContextChars;
        }
    }

    /**
     * 学生模拟数据配置。
     *
     * @param dataFile 本地 JSON 数据文件路径
     */
    public record Student(@NotBlank String dataFile) {

        /**
         * 设置默认学生数据文件。
         */
        public Student {
            dataFile = dataFile == null ? "./data/students/students.json" : dataFile;
        }
    }

    /**
     * 内容安全配置。
     *
     * @param sensitiveWords 请求和上传文档的敏感词列表
     */
    public record Security(@NotNull List<String> sensitiveWords) {

        /**
         * 设置示例敏感词并生成不可变列表。
         */
        public Security {
            sensitiveWords = sensitiveWords == null
                    ? List.of("敏感词示例", "赌博网站", "爆炸物制作")
                    : List.copyOf(sensitiveWords);
        }
    }

    /**
     * 日志存储配置。
     *
     * @param directory 滚动日志保存目录
     */
    public record Logging(@NotBlank String directory) {

        /**
         * 设置默认日志目录。
         */
        public Logging {
            directory = directory == null ? "./logs" : directory;
        }
    }
}
