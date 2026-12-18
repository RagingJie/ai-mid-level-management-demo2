# 测试示例与预期结果

## 1. 测试说明

- 先按 [DEPLOYMENT.md](DEPLOYMENT.md) 启动应用，地址为 `http://localhost:4399`。
- 示例中的 `documentId`、`chunkId`、`traceId`、`timestamp`、相似度分数和模型自然语言回答均可能变化。
- 学生脱敏、敏感词拦截、错误码和降级行为可做确定断言。
- 普通对话及“有召回的 RAG 问答”需要 `DEEPSEEK_API_KEY`；其他示例不需要。
- 下列手工响应是**预期示例**，不是对真实 DeepSeek 已执行结果的声明。

## 2. 学生画像脱敏

请求：

```bash
curl "http://localhost:4399/api/v1/students/S2024001/profile"
```

预期关键结果：HTTP `200`，`code=0`，且响应不含原始姓名、手机号、身份证号和邮箱。

```json
{
  "code": 0,
  "data": {
    "studentId": "S2024001",
    "name": "张*明",
    "idNumber": "110101********1238",
    "phone": "138****8000",
    "email": "z***@example.com",
    "className": "高二（1）班",
    "tags": ["学习稳定", "数学优势", "英语待提升"]
  }
}
```

不存在的学生：

```bash
curl -i "http://localhost:4399/api/v1/students/S9999999/profile"
```

预期 HTTP `404`，业务码 `40401`，`message=学生不存在`。

错误学号格式：

```bash
curl -i "http://localhost:4399/api/v1/students/123/profile"
```

预期 HTTP `400`，业务码 `40000`。

## 3. 文档上传与本地召回

上传项目自带示例：

```bash
curl -X POST "http://localhost:4399/api/v1/rag/documents" \
  -F "file=@samples/scholarship.md"
```

预期 HTTP `200`：

```json
{
  "code": 0,
  "data": {
    "documentId": "动态 UUID",
    "fileName": "scholarship.md",
    "chunkCount": 1
  }
}
```

本地检索，不需要密钥：

```bash
curl -X POST "http://localhost:4399/api/v1/rag/search" \
  -H "Content-Type: application/json" \
  -d '{"question":"奖学金申请条件是什么","topK":2}'
```

预期：

- `data` 非空，按 `score` 降序排列。
- 第一条 `fileName=scholarship.md`。
- `content` 包含“奖学金申请条件”或示例文档中的相关切片。
- 不调用 DeepSeek，因此无密钥也能完成。

不支持的文件类型：

```bash
curl -i -X POST "http://localhost:4399/api/v1/rag/documents" \
  -F "file=@README.md;filename=rules.pdf;type=application/pdf"
```

预期 HTTP `415`，业务码 `41501`，`message=仅支持 TXT 和 Markdown 文件`。

## 4. RAG 问答

### 4.1 有资料召回

完成第 3 节上传后执行：

```bash
curl -X POST "http://localhost:4399/api/v1/rag/query" \
  -H "Content-Type: application/json" \
  -d '{"question":"申请奖学金需要什么条件","topK":3}'
```

预期关键结构：

```json
{
  "code": 0,
  "data": {
    "answer": "根据资料动态生成的简洁回答",
    "sources": [
      {
        "fileName": "scholarship.md",
        "content": "包含申请条件的脱敏切片",
        "score": 0.35
      }
    ],
    "provider": "deepseek",
    "model": "deepseek-flash",
    "degraded": false
  }
}
```

应检查回答是否以 `sources` 为依据，而不是只检查文字完全相等。

### 4.2 无可靠召回

不先上传文档，重启应用清空内存索引后执行：

```bash
curl -X POST "http://localhost:4399/api/v1/rag/query" \
  -H "Content-Type: application/json" \
  -d '{"question":"🤖🤖🤖"}'
```

预期 HTTP `200`，无需密钥，也不会调用模型：

```json
{
  "code": 0,
  "data": {
    "answer": "未检索到足够的本地知识库内容，请补充相关文档或调整问题。",
    "sources": [],
    "provider": null,
    "model": null,
    "degraded": true
  }
}
```

## 5. 通用 DeepSeek 对话

```bash
curl -X POST "http://localhost:4399/api/v1/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{"message":"请用一句话介绍你自己"}'
```

预期 `data.provider=deepseek`、`data.model=deepseek-flash`，`answer` 为动态模型回答。若回答含手机号、邮箱或身份证号，网关会在返回前脱敏。

未配置密钥时，预期 HTTP `503`：

```json
{
  "code": 50301,
  "message": "未配置 DEEPSEEK_API_KEY，暂时无法调用模型",
  "data": null
}
```

## 6. 敏感词与参数校验

```bash
curl -i -X POST "http://localhost:4399/api/v1/rag/search" \
  -H "Content-Type: application/json" \
  -d '{"question":"敏感词示例"}'
```

预期 HTTP `400`、业务码 `40001`，请求不会进入模型。

空白对话问题：

```bash
curl -i -X POST "http://localhost:4399/api/v1/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{"message":"   "}'
```

预期 HTTP `400`、业务码 `40000`，错误信息指出问题不能为空。

## 7. 日志脱敏验证

1. 访问学生接口并查看控制台与 `logs/ai-platform.log`。
2. 访问日志只应出现方法、路径、状态码、耗时和 `traceId`，不出现原始学生响应。
3. 模型日志只出现场景、提供方、模型、耗时和异常类型。
4. 自动化测试会验证包含 `phone=13800138000 apiKey=test-secret` 的日志消息经转换器后不再包含原值。

## 8. 自动化测试

使用 JDK 17 在项目根目录执行：

```bash
mvn test
```

覆盖范围：

- 统一网关适配器路由、默认系统提示词、结果脱敏和失败审计。
- DeepSeek 请求路径、认证头、消息 JSON、成功转换、401 和缺少密钥；HTTP 全部由 Mock 替代。
- 中文本地向量相关性、归一化和长文本切片边界。
- RAG 有召回问答、无召回降级和提示词上下文。
- 学生画像字段脱敏和不存在分支。
- 全 Spring 上下文的上传、检索、学生、对话、敏感词、文件类型与健康检查接口。
- Logback 控制台/文件共用的消息脱敏转换器。
