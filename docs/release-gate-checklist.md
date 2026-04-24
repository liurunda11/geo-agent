# Release Safety Gate Checklist

发布前必须全部通过：

- 单元测试通过（`GeoAgentControllerTest` 及核心服务测试）
- 关键接口契约回归：`/api/v1/geo/chat`、`/analyze`、`/optimize`、`/session/{id}`、`/metrics/kpi`
- 冲突处理验证：`/report/{sessionId}/task` 在版本冲突时返回 `409 + data.nextAction`
- 安全配置检查：生产环境设置 `GEO_API_KEY` 与 `DOUBAO_API_KEY`
- 观测检查：`/metrics/events` 有实时事件、`/metrics/kpi` 能产出 stage/result/latency 指标

阻断条件（任一命中禁止发布）：

- 测试失败
- 关键接口返回码偏离契约
- 未配置生产 API Key
- 冲突提示字段缺失（`latestVersion`、`nextAction`、`hint`）
