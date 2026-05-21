# predix-matching-engine

PrediX 撮合与业务编排核心服务：订单簿、限价/市价撮合、成交记录、链上执行任务调度。

## 技术栈

- Java 21 · Spring Boot 3.4 · Maven
- PostgreSQL · Redis · RabbitMQ · Flyway
- OpenAPI (springdoc) · Actuator · Prometheus

## 快速启动

### 本地（需 PostgreSQL / Redis / RabbitMQ）

```bash
cd predix-matching-engine
mvn spring-boot:run
```

默认连接 `localhost` 上的依赖，可通过环境变量覆盖（见 `application.yml`）。

### Docker Compose

```bash
docker compose up --build
```

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- RabbitMQ UI: http://localhost:15672 (predix/predix)
- Health: http://localhost:8080/actuator/health
- Prometheus: http://localhost:8080/actuator/prometheus

### 测试

```bash
# 需要 Java 21+（推荐 Temurin 21 或 Homebrew openjdk）
export JAVA_HOME=$(/usr/libexec/java_home -v 21 2>/dev/null || echo "$JAVA_HOME")
mvn verify
```

- 默认单元测试 + H2 集成测试（无需 Docker）
- Testcontainers 全链路集成测试（需 Docker）：

```bash
mvn verify -Pintegration
```

## API 示例

### 下单

```bash
curl -s -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -H "X-BFF-User-Id: user-001" \
  -d '{
    "marketId": "mkt-demo",
    "outcomeId": "yes",
    "userId": "user-001",
    "side": "BUY",
    "orderType": "LIMIT",
    "price": "0.55",
    "quantity": "10",
    "clientOrderId": "cli-001"
  }'
```

### 撤单

```bash
curl -s -X POST http://localhost:8080/api/v1/orders/{orderId}/cancel
```

### 订单簿深度

```bash
curl -s http://localhost:8080/api/v1/orderbooks/mkt-demo/yes/depth?levels=10
```

### 成交列表

```bash
curl -s "http://localhost:8080/api/v1/trades?marketId=mkt-demo&page=0&size=20"
```

统一响应结构：`{ code, message, data, traceId, timestamp }`

## 撮合规则（摘要）

- **限价单**：价格优先 → 同价时间优先（FIFO）；未成交部分挂单。
- **市价单**：立即吃单；无流动性则拒绝；流动性不足则部分成交。
- **成交价**：以挂单方（maker）价格成交。
- 详见 [docs/matching-rules.md](docs/matching-rules.md)

## 幂等与重试

| 场景 | 机制 |
|------|------|
| 重复下单 | `user_id` + `client_order_id` 唯一约束 + Redis/DB 响应缓存 |
| MQ 消费 | `messageId` Redis 去重 |
| 链上任务 | `idempotency_key` 唯一；失败指数退避；超限进 DLQ |

详见 [docs/mq-retry.md](docs/mq-retry.md)

## 与外部服务边界

| 服务 | 职责 | 本服务交互 |
|------|------|------------|
| **market-schema** | 市场/结果状态权威 | 下单前校验 OPEN；outcome 合法性 |
| **CTF Gateway** | 标准链上交易提交 | `submitTrade` / `cancelOrderOnChain` |
| **indexer** | 链上索引回查 | 可选对账 |
| **BACP** | 用户资金托管 | **不经过**本引擎 |
| **oracle-ops / UMA** | 结果裁决 | **不经过**本引擎 |
| **BFF** | 聚合 API、鉴权 | `X-BFF-User-Id` 头（签名校验预留） |

## 项目结构

```
src/main/java/com/predix/matching/
  controller/  service/  engine/  domain/  repository/
  client/  mq/  config/  exception/  idempotency/
docs/  docker/  scripts/
```

## 文档

- [架构说明](docs/architecture.md)
- [撮合规则](docs/matching-rules.md)
- [MQ 与重试](docs/mq-retry.md)
