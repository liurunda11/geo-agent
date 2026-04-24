# GEO Agent Tracking Plan (v1)

## Event Schema

所有前端埋点统一使用以下字段：

- `sessionId`: 会话编号
- `stage`: 业务阶段（`CHAT`/`ANALYZE`/`OPTIMIZE`/`PLAN`/`EXECUTION`）
- `result`: 执行结果（`SUCCESS`/`FAILED`/`CONFLICT`）
- `errorCode`: 错误码（HTTP 或业务码，成功时可为空）
- `latencyMs`: 耗时毫秒

## Core Events

- `chat_message_sent`
- `analysis_generated`
- `optimization_generated`
- `plan_confirmed`
- `plan_cancelled`
- `execution_task_status_updated`
- `execution_task_review_updated`
- `execution_task_conflict`
- `deliverable_exported`

## KPI Mapping

- 计划确认率：`plansConfirmed / plansCreated`
- 流程调整率：`(plansCancelled + fallbackAskInfoInserted + fallbackAnalyzeInserted) / plansCreated`
- 成功率：`resultCounts.SUCCESS / (SUCCESS + FAILED + CONFLICT)`
- P95 延迟：`latency.p95Ms`

## API

- `GET /api/v1/geo/metrics/events`: 原始埋点计数与最近事件
- `GET /api/v1/geo/metrics/kpi`: Flow KPI + Telemetry KPI 聚合
