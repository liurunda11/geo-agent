# GEO Agent Defect Severity and SLA

## Severity Definition

### P0 - Critical

- Core business flow unavailable (analyze / session / task update / export all fail)
- Data corruption or irreversible data loss
- Security incident with immediate business impact

**Response SLA**
- Acknowledge: within 15 minutes
- Mitigation plan: within 30 minutes
- Temporary workaround: within 2 hours
- Full fix target: within 24 hours

### P1 - High

- Major function degraded with no acceptable workaround
- Release-blocking regression in key UAT scenarios
- Persistent failures for a primary user role (operator/optimizer)

**Response SLA**
- Acknowledge: within 1 hour
- Mitigation plan: within 4 hours
- Temporary workaround: within 1 business day
- Full fix target: within 3 business days

### P2 - Medium

- Non-blocking functional defect with workaround
- UX/usability issue reducing efficiency but not preventing delivery
- Inconsistent but recoverable behavior in non-critical path

**Response SLA**
- Acknowledge: within 4 hours
- Triage decision: within 1 business day
- Fix target: next scheduled iteration

### P3 - Low

- Minor UI text/layout issue
- Nice-to-have enhancement
- Cosmetic or low-frequency edge case

**Response SLA**
- Acknowledge: within 1 business day
- Prioritize during backlog grooming
- Fix target: when capacity allows

---

## Incident Workflow

1. **Detect**
- Source: UAT, monitoring, user feedback, internal QA

2. **Classify**
- Assign severity (P0-P3)
- Assign owner and reviewer

3. **Contain**
- Provide workaround or feature toggle strategy

4. **Fix and Verify**
- Add/adjust automated tests for regression prevention
- Re-run critical UAT checklist before close

5. **Postmortem (P0/P1 mandatory)**
- Root cause
- Blast radius
- Prevention action items with owners and due dates

---

## Release Rules by Severity

- **P0**: Stop release immediately
- **P1**: Release only with explicit product + engineering approval and workaround documented
- **P2/P3**: Can release with known-issues record

---

## Suggested Tracking Fields

- Ticket ID
- Severity
- Environment
- Repro steps
- Impacted flow
- Workaround
- Root cause
- Owner
- ETA
- Verification evidence
