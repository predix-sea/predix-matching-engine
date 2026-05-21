# PrediX Matching Engine — Architecture

## Overview

`predix-matching-engine` is the core off-chain matching and lifecycle orchestration service for PrediX binary (Phase-1) markets. It owns the order book, matching logic, trade records, and chain-execution task scheduling. It does **not** resolve markets (UMA/oracle-ops) or custody user funds (BACP).

## Components

```
┌─────────────┐     ┌──────────────────┐     ┌─────────────────────┐
│  BFF / API  │────▶│ Matching Engine  │────▶│ predix-market-schema │
└─────────────┘     │  (this service)  │     └─────────────────────┘
                    │                  │
                    │  ┌────────────┐  │     ┌─────────────────────┐
                    │  │ In-Memory │  │     │  CTF Gateway (mock)  │
                    │  │ Order Book│  │────▶│  chain submission    │
                    │  └────────────┘  │     └─────────────────────┘
                    │        │         │
                    │   PostgreSQL     │
                    │   Redis (idem)   │
                    │   RabbitMQ       │
                    └──────────────────┘
```

## Layering

| Layer | Responsibility |
|-------|----------------|
| `controller` | REST API, validation, unified `ApiResponse` |
| `service` | Transactions, orchestration, idempotency |
| `engine` | Price-time priority matching (in-memory) |
| `domain` | JPA entities and enums |
| `repository` | Persistence |
| `client` | market-schema, CTF gateway, indexer |
| `mq` | Event publishing and async execution consumers |
| `idempotency` | Redis + DB deduplication |

## Data flow — Place order

1. Validate request and market status (OPEN only).
2. Idempotency check (`user_id` + `client_order_id`).
3. Persist order (NEW), emit `ORDER_CREATED`.
4. Match against in-memory book (price-time FIFO).
5. Persist trades, update maker/taker remaining quantities.
6. Emit `ORDER_MATCHED`, `TRADE_EXECUTED`, create `execution_task`, publish to MQ.
7. Return unified response with trades.

## Boundaries

- **market-schema**: source of truth for market/outcome status.
- **CTF gateway**: standard trade/cancel submission; no custom settlement contracts in engine.
- **indexer**: optional read-back for reconciliation.
- **BACP**: funding/settlement path; engine never touches custody.

## Consistency

- All writes in `@Transactional` service methods.
- Pessimistic locks on cancel and maker updates.
- In-memory book rebuilt from open orders on startup (`OrderBookWarmup`).
