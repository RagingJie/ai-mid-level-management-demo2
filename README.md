# AI 应用适配中台原型

基于 JDK 17、Spring Boot 3.5.16 和 Maven 的极简 AI 应用中台，默认服务端口为 `4399`。

## 已实现功能

- **统一 Agent 网关**：业务代码只依赖 `AgentGateway`，DeepSeek 私有协议封装在适配层。
- **DeepSeek 接入**：官方 OpenAI 兼容聊天接口、环境变量密钥、连接/读取超时和稳定错误码。
- **简易 RAG**：TXT/Markdown 上传、敏感词校验、切片、本地向量化、余弦召回、提示词增强和来源返回。
- **学生画像**：读取本地 JSON 模拟数据，返回脱敏后的学生标签和基础字段。
- **基础安全**：输入敏感词过滤、请求追踪、模型调用审计、响应脱敏，以及控制台/文件日志统一脱敏。
- **工程化验证**：单元测试、HTTP 协议适配测试和全 Spring 上下文接口测试。

## 调用链

```text
Controller
   ↓
应用服务（普通对话 / RAG）
   ↓
AgentGateway（统一接口）
   ↓
DeepSeekAdapter（可替换的底座适配层）
   ↓
DeepSeek API

RAG 旁路：上传 → 切片 → 本地向量 → 内存索引 → 检索 → AgentGateway
```

## 快速开始

```bash
# 必须先使用 JDK 17；真实模型调用前另行设置 DEEPSEEK_API_KEY
mvn clean test
mvn spring-boot:run
```

无 API Key 时仍可访问健康检查、学生画像、文档上传和本地检索。完整配置、Windows 启动方式和 JAR 部署见独立文档。

## 交付文档

- [API.md](API.md)：独立接口文档、字段、错误码和 curl 示例。
- [DEPLOYMENT.md](DEPLOYMENT.md)：独立部署说明、配置表、日志与底座替换步骤。
- [TEST_EXAMPLES.md](TEST_EXAMPLES.md)：可执行 Demo、预期结果及自动化测试范围。

## 原型限制

本地特征向量不等于语义 Embedding；内存索引重启丢失，不支持多实例共享。项目未启用认证和 HTTPS，仅用于本地开发演示，不应直接暴露公网。

