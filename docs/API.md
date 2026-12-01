# SmartXerox Print Queue Service API

Base URL: http://localhost:8087/api/v1/print-jobs

- POST / — create a job from a paid order
- GET /{jobId} — token-protected job status
- GET /shop/{shopId} — admin-key protected job list
- GET /agent/next?printerId= — print-agent polling endpoint
- GET /agent/{jobId}/document — secure document download for agent
- PATCH /agent/{jobId}/status — print agent status updates
- GET /health — public
