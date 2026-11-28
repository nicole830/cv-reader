# 简历评估服务
一个基于Spring Boot开发的简历评估应用，借助AI实现简历字段提取与业务规则校验。

## 项目概述
该服务用于处理上传的简历文档，通过大语言模型提取关键信息，并按照既定业务标准对提取的数据做校验，以此完成人才评估工作。

## 功能特性
- **文档上传**：提供REST接口，支持PDF、DOC、DOCX、TXT格式文件
- **AI信息提取**：调用大模型提取工作经历年份、技能、语言能力、职业发展诉求
- **业务规则校验**：依据预设条件对提取出的字段进行合法性校验
- **结构化JSON返回**：返回提取到的信息以及各项校验结果

## 技术栈
- Java 21
- Spring Boot 3.5.5
- Spring AI + OpenAI客户端（对接Ollama）
- Apache Tika：文档解析
- Evrete规则引擎：数据校验
- Gradle 构建工具

## 环境前置要求
- Java 21 及以上版本
- Ollama 本地运行，端口11434
- Ollama中已有可用的对话模型；模型由 `application.properties` 的
  `spring.ai.openai.chat.options.model` 指定（本地默认 `qwen2.5:1.5b`）

### Ollama 部署步骤
1. 访问 [https://ollama.ai](https://ollama.ai) 安装Ollama
2. 拉取你配置的模型：
```bash
ollama pull qwen2.5:1.5b
```
3. 验证Ollama服务是否正常运行：
```bash
curl [http://localhost:11434/api/tags](http://localhost:11434/api/tags)
```

## 快速启动
1. 克隆代码仓库
2. 编译并启动应用：
```bash
./gradlew bootRun
```
3. 应用启动后监听8080端口

## API接口文档
OpenAPI 描述由 springdoc 在运行时根据控制器生成：
`http://localhost:8080/api-docs`（Swagger UI 在 `/swagger-ui.html`）。仓库里不再维护手写的
`openapi.yaml`，避免文档与代码不一致。

### 上传并评估简历
**接口地址：** `POST /api/cv/upload`
**请求头Content‑Type：** `multipart/form‑data`
**请求参数：**
- `file`（必填）：简历文档文件

**支持文件类型：**
- PDF (application/pdf)
- DOC (application/msword)
- DOCX (application/vnd.openxmlformats‑officedocument.wordprocessingml.document)
- TXT (text/plain)

**成功返回示例：**
```json
{
  "success": true,
  "status": "success",
  "message": "Processing completed with validation",
  "filename": "example-cv.pdf",
  "uploaded_at": "2024-01-01T10:00:00",
  "extracted_fields": {
    "years_of_employment": [2023, 2024],
    "total_years_of_employment": 2.0,
    "skills": ["Java", "Spring", "AI", "Machine Learning"],
    "languages": ["English", "Hungarian"],
    "aspirations": ["GenAI expert", "Java development"]
  },
  "validation_result": {
    "validations": [
      {"field_name": "yearsOfEmployment", "is_valid": true, "message": "Experience within required range (0-2 years): 2"},
      {"field_name": "skills", "is_valid": true, "message": "Required skills (Java and AI/LLM) found"},
      {"field_name": "languages", "is_valid": true, "message": "Required languages (Hungarian and English) found"},
      {"field_name": "aspirations", "is_valid": true, "message": "Career aspirations align with GenAI and Java expertise"}
    ],
    "overall_valid": true
  }
}
```

成功时返回 **201 Created**。字段键为 `snake_case`（见 DTO 上的 `@JsonProperty`），
`field_name` 保留规则里使用的 Java 属性名。

## 业务校验规则
程序会将简历提取内容与下面的评判标准做比对：

### 工作经历年份
- **规则**：工作经历年限必须在0‑2年之间
- **校验逻辑**：优先使用模型返回的 `total_years_of_employment`（重叠合并、忽略空档）；
  模型未返回时，退化为按年份列表覆盖的日历年数（`最大值 - 最小值 + 1`）估算，并在提示文案中标注“估算”

### 技能要求
- **规则**：简历必须同时包含Java相关技术以及AI/大模型相关技术
- **Java匹配关键词**：java、spring、hibernate、maven、gradle
- **AI匹配关键词**：llm、large language model、ai、machine learning、nlp、genai、gpt、bert、artificial intelligence
- **匹配方式**：整词匹配，`javascript` 不算 Java，`email` 不算 AI

### 语言能力
- **规则**：必须同时掌握匈牙利语与英语
- **匈牙利语关键词**：hungarian、magyar
- **英语关键词**：english

### 职业发展诉求
- **规则**：职业诉求需要同时体现对生成式AI与Java方向的意向
- **GenAI关键词**：genai、gen ai、generative ai、ai
- **Java关键词**：java

## 单元&集成测试
执行全套测试：
```bash
./gradlew test
```
测试覆盖范围：
- 控制器测试（Mockito 直接调用）：成功返回 `201`、缺失/空文件守卫
- 服务层测试（使用真实 Evrete 规则库）：成功链路、超限/类型拒绝、模型失败（`503`）、超时（`504`）
- 文档解析集成测试：使用 `src/test/resources/test-files` 下的真实 PDF（真实 Tika + 打桩 LLM）
- 规则引擎测试：词边界关键词匹配、字段缺失分支、年限退化口径
- 真实端到端测试：连本机 Ollama；`localhost:11434` 不可达时会跳过（而不是失败）

## 开发相关
### 常用构建命令
```bash
./gradlew build          # 构建项目
./gradlew test           # 执行测试
./gradlew bootRun        # 启动应用
./gradlew clean build    # 清理后重新构建
```

### 应用配置文件
`src/main/resources/application.properties` 核心配置项
```properties
# AI相关配置
spring.ai.openai.base-url=[http://localhost:11434](http://localhost:11434)
spring.ai.openai.api-key=ollama
spring.ai.openai.chat.options.model=qwen2.5:1.5b
spring.ai.openai.connect-timeout-seconds=5
spring.ai.openai.read-timeout-seconds=120
spring.ai.openai.max-attempts=2

# 文件上传大小限制
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=5MB
app.upload.max-file-size=5242880

# 允许上传的文件类型
app.upload.allowed-types=application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,text/plain
```

## 健康检查接口
可通过该接口监控服务运行状态
```
GET [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
```

## 使用示例
### cURL调用示例
```bash
curl -X POST [http://localhost:8080/api/cv/upload](http://localhost:8080/api/cv/upload) \
  -H "Content-Type: multipart/form-data" \
  -F "file=@path/to/your/cv.pdf"
```

### 简历校验通过参考条件
一份简历想要全部校验通过，需要满足：
- 工作经历0‑2年
- 同时出现Java技术栈以及AI/机器学习相关技能
- 语言能力同时包含匈牙利语和英语
- 个人简介/职业目标体现出对生成式AI、Java开发方向的意向

## 异常处理

失败一律通过业务异常由全局异常处理器映射为对应状态码，不再以 `201` + 错误体返回：

| 状态码 | 触发原因 |
|---|---|
| 400 | 缺少/空的 `file` 分片、空文件、超过配置上限、multipart 格式错误 |
| 415 | 探测到的真实内容类型不在白名单 |
| 422 | 文档无法解析，或没有可读文本 |
| 503 | AI 服务不可用或未返回可用结构化结果 |
| 504 | AI 服务超时 |
| 500 | 其它未预期异常（细节只进日志，不返回给调用方） |

**错误返回示例：**
```json
{
  "status": "error",
  "message": "Invalid file type (application/x-msdownload). PDF, DOC, DOCX, and TXT files are supported",
  "filename": null,
  "uploaded_at": "2024-01-01T10:00:00"
}
```