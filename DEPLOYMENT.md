# 部署与运行说明

## 1. 环境要求

| 软件 | 要求 |
|---|---|
| JDK | 17，必须配置 `JAVA_HOME` |
| Maven | 3.8+，开发验证使用 3.9.9 |
| 操作系统 | Windows、Linux 或 macOS |
| 网络 | 首次构建需要下载 Maven 依赖；真实模型调用需要访问 DeepSeek |
| API Key | 可选；只有普通对话和有召回的 RAG 问答需要 |

本机默认 Java 如果是 8，不要修改项目降级。请先切换到 JDK 17，再执行构建。

## 2. 目录与运行数据

```text
ai-mid-level-management-demo2/
├── pom.xml
├── src/main/java/                 # Spring 源码
├── src/main/resources/            # application.yml、logback-spring.xml
├── src/test/java/                 # 单元与接口集成测试
├── data/students/students.json    # 可直接查看的模拟学生数据
├── data/uploads/                  # 运行时保存的上传原文
├── samples/scholarship.md         # RAG 测试文档
└── logs/ai-platform.log           # 运行时滚动日志
```

相对路径均以**项目根目录**为工作目录。打包部署时需同时携带 `data/students/students.json`，或通过配置指定新的绝对路径。

## 3. 配置说明

所有应用配置集中在 `src/main/resources/application.yml`，不使用 `@Value` 散落注入，而由 `RagProperties` 的 `@ConfigurationProperties(prefix = "rag")` 统一绑定。

| 配置 | 默认值 | 说明 |
|---|---|---|
| `server.port` | `4399` | HTTP 端口 |
| `rag.agent.provider` | `deepseek` | 当前底座适配器 |
| `rag.deepseek.base-url` | `https://api.deepseek.com` | DeepSeek 接口根地址 |
| `rag.deepseek.api-key` | `${DEEPSEEK_API_KEY:}` | 只从环境变量读取，禁止提交真实密钥 |
| `rag.deepseek.model` | `deepseek-flash` | 当前官方对话模型 |
| `rag.deepseek.connect-timeout` | `5s` | HTTP 连接超时 |
| `rag.deepseek.read-timeout` | `60s` | HTTP 读取超时 |
| `rag.document.upload-dir` | `./data/uploads` | 上传文件目录 |
| `rag.document.max-document-count` | `100` | 内存文档上限 |
| `rag.retrieval.top-k` | `3` | 默认召回数 |
| `rag.retrieval.min-score` | `0.08` | 最低相似度阈值 |
| `rag.student.data-file` | `./data/students/students.json` | 学生 JSON 文件 |
| `rag.logging.directory` | `./logs` | 本地日志目录 |

非敏感配置也可通过 Spring Boot 标准的外部配置方式覆盖，例如环境变量 `RAG_DEEPSEEK_MODEL` 对应 `rag.deepseek.model`。

## 4. Windows 构建与启动

以下命令在 PowerShell 中执行。将 JDK 路径替换成实际安装位置：

```powershell
$env:JAVA_HOME = "D:\SoftWare\jdk\jdk-17.0.0.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
mvn -version
```

### 4.1 无密钥启动

未配置密钥也可以启动，学生画像、文档上传、本地检索和健康检查均可用：

```powershell
mvn clean spring-boot:run
```

### 4.2 配置 DeepSeek 后启动

只设置当前终端的环境变量，不要把密钥写入 YAML、源码或命令历史截图：

```powershell
$env:DEEPSEEK_API_KEY = "替换为你自己的密钥"
mvn spring-boot:run
```

看到端口 `4399` 的启动日志后，另开终端验证：

```powershell
curl.exe "http://localhost:4399/actuator/health"
```

## 5. 打包为可执行 JAR

在项目根目录执行：

```powershell
mvn clean package
java -jar "target\ai-agent-mid-platform-1.0.0-SNAPSHOT.jar"
```

Linux/macOS 对应命令：

```bash
export JAVA_HOME=/path/to/jdk-17
export PATH="$JAVA_HOME/bin:$PATH"
export DEEPSEEK_API_KEY="替换为你自己的密钥"
mvn clean package
java -jar target/ai-agent-mid-platform-1.0.0-SNAPSHOT.jar
```

如使用独立部署目录，目录应至少包含：

```text
部署目录/
├── ai-agent-mid-platform-1.0.0-SNAPSHOT.jar
└── data/students/students.json
```

应用启动时会创建上传和日志目录。

## 6. 验证与测试

```powershell
mvn test
curl.exe "http://localhost:4399/actuator/health"
curl.exe "http://localhost:4399/api/v1/students/S2024001/profile"
```

完整手工接口示例和预期结果见 [TEST_EXAMPLES.md](TEST_EXAMPLES.md)，字段定义见 [API.md](API.md)。

## 7. 日志与脱敏

- 本项目包的日志级别为 `DEBUG`，其他依赖默认 `INFO`。
- 控制台与 `logs/ai-platform.log` 使用同一脱敏转换器。
- 文件按日期和大小滚动：单文件 10MB、保留 7 天、总量上限 100MB。
- 模型调用日志只记录场景、提供方、模型、耗时和异常类型，不记录提示词、回答或密钥。
- 请求访问日志不记录查询参数；手机号、邮箱、身份证号、Bearer 令牌及常见敏感键值会在输出前脱敏。

## 8. 更换模型底座

1. 新增 `AgentProviderAdapter` 实现并注册为 Spring Bean。
2. 在适配器内完成私有请求/响应与 `AgentCommand`/`AgentResult` 的转换。
3. 在 YAML 中把 `rag.agent.provider` 改为新适配器的 `provider()` 值。
4. 学生画像、普通对话应用服务和 RAG 应用服务不需要修改。

适配器名称必须唯一，否则应用启动失败。外部模型调用默认不自动重试，避免重复计费。

## 9. 原型边界

- 本地向量是中文词组/单字和英文单词的特征哈希，不是深度学习语义 Embedding；适合功能演示，不代表生产召回质量。
- 内存索引不支持多实例共享，重启后需重新上传；原文文件不会自动恢复为索引。
- 当前没有用户认证、对象级权限、HTTPS、限流和分布式追踪系统，不应直接暴露到公网。
- 敏感词与脱敏属于基础规则，不能替代完整的内容安全、数据分类分级和审计制度。
