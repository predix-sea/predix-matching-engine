# MQ & Retry Design

## Topology

| Resource | Name |
|----------|------|
| Exchange | `predix.matching.exchange` (topic) |
| Events queue | `predix.matching.events` |
| Execution queue | `predix.matching.execution` |
| DLQ | `predix.matching.dlq` |

Routing keys:
- `events.*` — domain events (`ORDER_CREATED`, `TRADE_EXECUTED`, …)
- `execution.task` — on-chain execution work items
- `dlq.failed` — poison messages after max retries

## Message tracking

Each message carries:
- `messageId` — unique per publish
- `correlationId` — trace / task reference

HTTP requests use `X-Trace-Id` (generated if absent).

## Execution consumer retry

1. Consumer acquires Redis key `mq:execution:consumed:{messageId}` (7-day TTL) for idempotent consumption.
2. On CTF failure:
   - Increment `retry_count`
   - Exponential backoff: `baseDelay * 2^(retry-1)`
   - Status → `RETRYING`, set `next_retry_at`
3. Scheduler (`RetryScheduler`) re-publishes due tasks.
4. After `maxRetryCount` → status `DEAD`, message sent to DLQ.

## API retry

`POST /api/v1/execution-tasks/{id}/retry` manually re-queues a task if under retry limit.

## Idempotency layers

| Layer | Key |
|-------|-----|
| Orders | `user_id` + `client_order_id` (DB unique + Redis/DB cache) |
| Execution tasks | `idempotency_key` per trade/cancel |
| MQ consume | `messageId` Redis SETNX |
