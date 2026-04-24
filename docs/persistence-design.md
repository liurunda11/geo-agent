# GEO Config Persistence Design

## Recommendation

Prefer `PostgreSQL` for this project:

- Better JSON and text-query ecosystem for future template retrieval evolution.
- More robust DDL evolution and tooling compatibility with Flyway.
- Stronger consistency defaults for multi-operator configuration updates.

Use MySQL when your team already standardizes on it operationally.

## Table Split (business-oriented)

1. `cfg_platform_profile`
- One row per AI platform profile (Doubao, DeepSeek, Yuanbao, Qwen, etc.).
- Stores governance metadata: sample size, analyst, confidence, last validation date.

2. `cfg_platform_rule_item`
- N rows per profile.
- Stores normalized rule lines by `rule_type`:
  - `RECOMMENDATION_LOGIC`
  - `MAJOR_SOURCE`
  - `TITLE_PATTERN`
  - `CONTENT_PATTERN`

3. `cfg_analysis_framework_template`
- Operator-authored analysis templates by business category.
- Versioned and status-managed (`ACTIVE`, `DEPRECATED`, etc.).
- This is the primary "must-follow template" source during report generation.

4. `ops_template_revalidation_task`
- Auto/manual revalidation queue (e.g. low confidence profile).
- Tracks owner, due date, and lifecycle state.

5. `ops_template_change_log`
- Audit trail for compliance and rollback diagnosis.
- Records who changed what and why.

## How to enable

- PostgreSQL:
  - `SPRING_PROFILES_ACTIVE=postgres`
- MySQL:
  - `SPRING_PROFILES_ACTIVE=mysql`

Both profiles use Flyway and load schema from:
- `db/schema/postgresql`
- `db/schema/mysql`
