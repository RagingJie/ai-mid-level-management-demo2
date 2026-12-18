# AI 应用适配中台接口文档

## 1. 基本信息

- 开发环境地址：`http://localhost:4399`
- 数据格式：除文件上传外，请求与响应均使用 `application/json; charset=UTF-8`
- 文件上传：`multipart/form-data`，表单字段名为 `file`
- 当前原型不启用登录认证，仅限本地开发演示
- 每次响应包含 `traceId`，同时返回响应头 `X-Trace-Id`；调用方可传入符合 `[A-Za-z0-9-]{8,64}` 的同名请求头

### 1.1 统一响应结构

| 字段 | 类型 | 说明 |
|---|---|---|
| `code` | integer | `0` 表示成功，非 0 为业务错误码 |
| `message` | string | 响应说明 |
| `data` | object/array/null | 成功数据；失败时为 `null` |
| `traceId` | string | 请求追踪标识 |
| `timestamp` | string | ISO-8601 响应时间 |

成功示例：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "6a950f35-b72c-4b5d-9ca0-52ebf889c6f8",
  "timestamp": "2026-12-18T06:30:00Z"
}
```

## 2. 通用 Agent 对话

### `POST /api/v1/agent/chat`

上层业务只访问统一网关，当前由 DeepSeek 适配器调用官方兼容接口。

请求体：

| 字段 | 必填 | 限制 | 说明 |
|---|---|---|---|
| `message` | 是 | 非空，最长 4000 字符 | 用户问题 |

```bash
curl -X POST "http://localhost:4399/api/v1/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{"message":"请用一句话介绍你自己"}'
```

成功响应的确定结构如下，`answer` 内容由模型动态生成：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "answer": "我是一个 AI 助手。",
    "provider": "deepseek",
    "model": "deepseek-flash"
  },
  "traceId": "动态生成",
  "timestamp": "动态生成"
}
```

未配置 `DEEPSEEK_API_KEY` 时返回 HTTP `503`、业务码 `50301`，请求不会发往外部网络。

## 3. RAG 文档上传

### `POST /api/v1/rag/documents`

处理流程：格式与大小校验 → 敏感词校验 → UTF-8 文本解析 → 切片 → 本地向量化 → 内存索引。

限制：

- 仅支持 `.txt`、`.md`，不区分扩展名大小写。
- 文件必须非空且不超过 1MB。
- 原文保存在 `data/uploads/`，文件名替换为随机文档 ID，避免路径穿越。
- 向量索引只保存在内存中，重启后需要重新上传；最多保存 100 篇文档。

```bash
curl -X POST "http://localhost:4399/api/v1/rag/documents" \
  -F "file=@samples/scholarship.md"
```

成功示例：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "documentId": "b3f8fb45-f0d6-4a9c-b6af-e2fd9b5f0f81",
    "fileName": "scholarship.md",
    "chunkCount": 1
  },
  "traceId": "动态生成",
  "timestamp": "动态生成"
}
```

## 4. RAG 本地检索

### `POST /api/v1/rag/search`

仅执行本地向量检索，不调用 DeepSeek，适合无密钥时验证知识库。

| 字段 | 必填 | 限制 | 说明 |
|---|---|---|---|
| `question` | 是 | 非空，最长 2000 字符 | 检索问题 |
| `topK` | 否 | 1～10，默认 3 | 最大召回数量 |

```bash
curl -X POST "http://localhost:4399/api/v1/rag/search" \
  -H "Content-Type: application/json" \
  -d '{"question":"奖学金申请条件是什么","topK":2}'
```

返回字段：文档 ID、文件名、切片 ID、脱敏切片正文和余弦相似度。`score` 随切片与查询文本变化，不应写死断言。

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "documentId": "上传时返回的 ID",
      "fileName": "scholarship.md",
      "chunkId": "文档ID-1",
      "content": "# 学生奖学金申请说明……",
      "score": 0.35
    }
  ],
  "traceId": "动态生成",
  "timestamp": "动态生成"
}
```

## 5. RAG 问答

### `POST /api/v1/rag/query`

先执行本地召回，再把脱敏切片与问题交给统一 Agent 网关。请求字段与 `/search` 相同。

```bash
curl -X POST "http://localhost:4399/api/v1/rag/query" \
  -H "Content-Type: application/json" \
  -d '{"question":"申请奖学金需要什么条件","topK":3}'
```

有可靠召回时：

| 字段 | 说明 |
|---|---|
| `data.answer` | 模型回答，已做手机号、邮箱、身份证号等脱敏 |
| `data.sources` | 实际加入模型上下文的切片 |
| `data.provider` | 当前为 `deepseek` |
| `data.model` | 当前默认 `deepseek-flash` |
| `data.degraded` | `false` |

没有切片达到阈值时，不调用模型，返回 HTTP `200`：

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

## 6. 学生画像查询

### `GET /api/v1/students/{studentId}/profile`

- 学号格式：`S` 加七位数字。
- 数据源：本地 `data/students/students.json`，全部为虚构数据。
- 可用学号：`S2024001`、`S2024002`、`S2024003`。
- 姓名、身份证号、手机号、邮箱、标签和备注在服务端统一脱敏。

```bash
curl "http://localhost:4399/api/v1/students/S2024001/profile"
```

确定响应示例：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "studentId": "S2024001",
    "name": "张*明",
    "idNumber": "110101********1238",
    "phone": "138****8000",
    "email": "z***@example.com",
    "className": "高二（1）班",
    "tags": ["学习稳定", "数学优势", "英语待提升"],
    "remark": "近期学习状态稳定。"
  },
  "traceId": "动态生成",
  "timestamp": "动态生成"
}
```

学生不存在时返回 HTTP `404`、业务码 `40401`。

## 7. 健康检查

### `GET /actuator/health`

仅暴露健康状态，不展示配置或依赖详情。

```bash
curl "http://localhost:4399/actuator/health"
```

预期：`{"status":"UP"}`。

## 8. 错误码

| HTTP | 业务码 | 含义 |
|---:|---:|---|
| 400 | 40000 | 参数、JSON 或学号格式错误 |
| 400 | 40001 | 输入或上传文档命中敏感词 |
| 400 | 40002 | 上传文件为空 |
| 400 | 40003 | 文档没有可索引文本 |
| 404 | 40401 | 学生不存在 |
| 413 | 41301 | 文件超过 1MB |
| 415 | 41501 | 文件类型不是 TXT/Markdown |
| 500 | 50000 | 未预期内部错误，响应不包含堆栈 |
| 500 | 50010 | 文档读取或保存失败 |
| 502 | 50201 | 模型连接、超时或其他调用失败 |
| 502 | 50202 | 模型认证失败 |
| 502 | 50203 | 模型响应为空或结构不完整 |
| 503 | 50300 | 配置的模型适配器不存在 |
| 503 | 50301 | 未配置 `DEEPSEEK_API_KEY` |
| 503 | 50302 | 模型服务限流 |
| 503 | 50303 | 内存知识库达到容量上限 |

## 9. DeepSeek 契约依据

适配器按 2026-12-18 查阅的官方文档实现：

- [Your First API Call](https://api-docs.deepseek.com/)：根地址 `https://api.deepseek.com`，OpenAI 兼容格式。
- [Create Chat Completion](https://api-docs.deepseek.com/api/create-chat-completion)：`POST /chat/completions`，非流式 `stream=false`，读取 `choices[0].message.content`。
