# SmartXerox Print Queue Service API

Base URL: `http://localhost:8087/api/v1/print-jobs`

## Create print job
`POST /` — requires order access token. Validates paid/verified order, clean document and hash, printer shop ownership, and readiness.

```json
{
  "orderId": "00000000-0000-0000-0000-000000000001",
  "orderAccessToken": "order-token",
  "printerId": "00000000-0000-0000-0000-000000000002",
  "idempotencyKey": "queue-job-unique-key"
}
```
The initial policy allows one print job per order. It stores an idempotency token hash, not the raw order token.

## Job tracking
`GET /{jobId}` — requires `X-Order-Access-Token`.

## Shop job list
`GET /shop/{shopId}` — requires `X-Print-Queue-Admin-Key`.

## Print agent polling
`GET /agent/next?printerId={printerId}` — requires `X-Print-Agent-Key`. Returns the next queued job and marks it DISPATCHED; returns 204 when no job is available.

## Document download
`GET /agent/{jobId}/document` — requires agent key, only for DISPATCHED/PRINTING jobs. Queue service downloads from Document Service and verifies SHA-256 before sending PDF bytes.

## Agent status
`PATCH /agent/{jobId}/status` — requires agent key.

States: QUEUED → DISPATCHED → PRINTING → COMPLETED. PAUSED and FAILED paths are supported. Paper stock is consumed idempotently when printing starts. Print failure triggers refund initiation through Payment Service before the order is marked FAILED.

## Health
`GET /health` — public.
