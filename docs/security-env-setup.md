# GEO Agent 安全环境变量说明

## 目标

这份说明用于避免上线时遗漏关键安全配置，确保：

- 不在代码库中存放明文密钥
- 生产环境默认开启 API 鉴权与限流
- 前后端调用链路在不同环境下行为一致

## 配置文件约定

- 开发默认配置：`src/main/resources/application.yml`
- 生产覆盖配置：`src/main/resources/application-prod.yml`

## 必填环境变量

### 1) `DOUBAO_API_KEY`

- 用途：调用豆包模型接口的鉴权密钥
- 作用范围：所有需要真实模型推理的环境（测试联调/预发/生产）
- 在配置中的映射：
  - `langchain4j.doubao.api-key=${DOUBAO_API_KEY:}`

### 2) `GEO_API_KEY`

- 用途：保护 `/api/geo/**` 接口（由 `X-API-Key` 请求头携带）
- 作用范围：
  - 开发环境：可不填（便于本地调试）
  - 生产环境：必须填写
- 在配置中的映射：
  - `geo.api-protection.expected-key=${GEO_API_KEY:}`（dev）
  - `geo.api-protection.expected-key=${GEO_API_KEY}`（prod，强制）

## 可选环境变量

### `GEO_RATE_LIMIT_PER_MINUTE`

- 用途：生产限流阈值（每分钟请求数）
- 默认值：`120`
- 在配置中的映射：
  - `geo.api-protection.rate-limit-per-minute=${GEO_RATE_LIMIT_PER_MINUTE:120}`

## 启动示例

### 开发模式（本地）

```bash
export DOUBAO_API_KEY="your-dev-doubao-key"
mvn spring-boot:run
```

### 生产模式（示例）

```bash
export SPRING_PROFILES_ACTIVE=prod
export DOUBAO_API_KEY="your-prod-doubao-key"
export GEO_API_KEY="your-prod-api-key"
export GEO_RATE_LIMIT_PER_MINUTE=120
mvn -Dspring-boot.run.profiles=prod spring-boot:run
```

## 前端联调注意事项

- 若后端开启 API 鉴权，前端需要设置：
  - `VITE_GEO_API_KEY`
  - `VITE_GEO_API_KEY_HEADER`（默认 `X-API-Key`）
- 前端埋点上报也会携带同一鉴权头（见 `src/utils/telemetry.js`）

## 上线前核对清单

- `DOUBAO_API_KEY` 已在部署平台配置
- `GEO_API_KEY` 已在部署平台配置
- 生产 profile 已启用（`prod`）
- 限流阈值已按业务量确认
- 未在任何 `yml`/代码中保留明文密钥
