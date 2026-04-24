# GEO Agent UAT Checklist

## Scope

This checklist validates the end-to-end product flow from a GEO operator perspective:

1. Project intake
2. Content/doc ingestion
3. Analysis report generation
4. Execution task management
5. Optimization output
6. Export and delivery

---

## Environment Readiness

- Backend is running on `http://127.0.0.1:8080`
- Frontend is running on `http://localhost:5175`
- API proxy works from frontend to backend
- Optional: Redis available (but fallback behavior must also be tested)

---

## Core UAT Scenarios

### UAT-01 New Project Initialization

**Steps**
- Open workspace
- Click "新开专案"
- Check session id refresh

**Expected**
- New `sessionId` generated
- No blocking error message
- Form state cleared

---

### UAT-02 Document Parsing

**Steps**
- Upload one text file (`.txt` or `.md`)
- Upload one binary office file (`.pdf`/`.docx`/`.pptx`)

**Expected**
- Both files are accepted and parsed
- File tags appear in UI
- No crash on unsupported file warning path

---

### UAT-03 Analysis Report Generation

**Steps**
- Fill required product fields
- Click "生成分析报告"

**Expected**
- API returns code `0`
- Report includes:
  - `businessGoals`
  - `priorityMatrix`
  - `executionPlan`
  - `weeklyReviewSummary`
- Report panel renders all sections

---

### UAT-04 Session Readback

**Steps**
- Call/trigger session reload (`GET /api/geo/session/{sessionId}`)

**Expected**
- Session returns `code=0`
- Latest report data is consistent with previous analysis
- No "session not found" popup for fresh project ids

---

### UAT-05 Execution Task Status Flow

**Steps**
- Change one task to `IN_PROGRESS`
- Change one task to `BLOCKED`
- Add blocked reason and result metric

**Expected**
- Update API returns `code=0`
- Task status, note, metric, blocked reason persisted
- `weeklyReviewSummary` updates accordingly

---

### UAT-06 Risk Board Behavior

**Steps**
- Use filters: `全部` / `仅高风险` / `仅阻塞` / `未填指标`
- Verify ordering and tags

**Expected**
- Filter result is correct
- Tasks are sorted by risk (High > Medium > Low)
- Risk tags match rule definitions

---

### UAT-07 Optimization Output

**Steps**
- Click "生成平台动作"

**Expected**
- API returns `code=0`
- Platform advice list exists for selected domestic platforms
- UI tab "平台动作" shows per-platform actions

---

### UAT-08 Export Delivery

**Steps**
- Click "导出交付"

**Expected**
- API returns `code=0`
- No false 404 when Redis is unavailable (local report fallback works)
- Export remains available after task updates

---

### UAT-09 Weekly Brief

**Steps**
- Click "复制客户周报文案"

**Expected**
- Clipboard copy success
- Brief contains:
  - task totals
  - completion rate
  - blocked rate
  - metric fill rate
  - weekly summary

---

## Non-Functional Checks

### NFT-01 Degraded Mode (Redis Down)

**Steps**
- Stop Redis
- Run UAT-03/05/08 again

**Expected**
- Analysis, task update, export still available
- No fatal backend exception

### NFT-02 Basic Performance

**Steps**
- Trigger analysis with medium content (1-2K chars)

**Expected**
- Response within acceptable product SLA (team-defined)
- UI remains responsive

---

## Release Gate

A build is release-ready only if:

- All UAT scenarios pass
- All non-functional checks pass
- No P0/P1 defect remains open
- Regression on previous stable scenarios is clean

---

## Suggested Regression Set (Every Iteration)

- UAT-03 Analysis
- UAT-05 Task flow
- UAT-06 Risk board
- UAT-08 Export
- NFT-01 Redis down fallback
