# vshop-mall

Backend for a virtual-goods mall with an LLM-powered customer-service agent. It covers authentication, products, ordering, coupons, multi-channel payment, automatic delivery, logistics and after-sale, and ships an AI agent that can look up a user's orders, payments, deliveries, after-sale tickets and coupons through tool calls.

**Stack**: Spring Boot 4 · JDK 17 · MyBatis · MySQL · Redis (Redisson) · RabbitMQ · Spring AI · JWT · Docker Compose

## Project layout

Single Maven module, layered by technical responsibility:

```
com.crystal.vshop
├── VshopMallApplication        entry point
├── common/                     constants, response codes, exceptions, unified Response, ThreadLocal auth context
├── config/                     web / Redis / thread-pool / interceptor registration
├── controller/                 HTTP endpoints (product, order, payment, after-sale, logistics, coupon, agent, admin)
│   └── interceptor/            user-token and admin-token interceptors
├── listener/                   RabbitMQ consumer (payment success → trigger delivery)
├── job/                        scheduled jobs (order timeout cancel / delivery compensation / pay-notify retry)
├── dto/                        request / response objects
├── service/                    business services
│   ├── auth/ product/ trade/ payment/ mail/ agent/    per-domain services and strategy implementations
│   └── flow/                   cross-module orchestration (create order, pay notify, delivery, login, agent chat)
├── model/                      business models ({module}/ entities, {module}/vo enums and value objects)
├── repository/                 data-access facade (interfaces + impl: PO ↔ model mapping, cache-first reads, transactions)
├── mapper/                     MyBatis mapper interfaces
├── entity/                     database PO classes
└── integration/                external systems
    ├── {module}/               integration interfaces (stock, code pool, payment gateways, SMS, mail, LLM, events…)
    ├── impl/                   implementations of those interfaces
    ├── gateway/                third-party HTTP / SDK clients (Alipay, WeChat Pay, Xunhupay, Ltzf, Aliyun SMS, KdNiao, GitHub…)
    ├── mq/                     RabbitMQ event publisher
    └── redis/                  Redis wrapper
```

## Key features

| Area | Highlights |
|------|-----------|
| Ordering | Strategy-tree orchestration: validate product → Redis Lua atomic stock pre-deduction → price calculator chain (base / member discount / coupon / shipping) → persist order (authoritative conditional DB deduction inside the transaction) → create payment order. Failures roll back stock precisely per stage. |
| Payment | Channel strategies for WeChat Pay, Alipay, Xunhupay, Ltzf and Mock. Payment orders are idempotent on `merchant_order_id`. Callback flow: verify signature → mark payment paid → mark order paid → publish event. |
| Eventual consistency | Payment-success events go through RabbitMQ to trigger delivery, with a synchronous fallback when MQ is unavailable. Every callback is persisted and retried with exponential backoff. Scheduled jobs compensate paid-but-undelivered orders and cancel unpaid timeouts. |
| Delivery | Routed by product type: redemption-code pool with atomic take, email delivery, express shipping, channel API, membership rights. The order state machine prevents duplicate code issuance. |
| Authentication | JWT access token plus Redis-whitelisted rotating refresh token; logout and kick-out take effect immediately. Login via phone, WeChat (MP / mini-program / open platform), GitHub and API token. |
| AI customer service | Spring AI multi-turn tool-calling loop with SSE streaming. Tools are auto-registered as Spring beans. Input guard chain, sliding-window and summary context compaction. Model configs and sessions are isolated per user; message sequence writes are protected by striped locks plus a unique index. |

## Quick start

### 1. Prerequisites

- JDK 17, Maven 3.9+
- MySQL 8, Redis. RabbitMQ is optional (delivery falls back to synchronous execution when disabled).

Middleware can be started with `docs/dev-ops/docker-compose-environment.yml`.

### 2. Initialise the database

```bash
mysql -uroot -p -e "CREATE DATABASE vshop_mall DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p vshop_mall < docs/dev-ops/mysql/sql/vshop_mall.sql
```

### 3. Configuration

Environment-specific values live in `src/main/resources/application-{dev,test,prod}.yml`; scenario configs are split under `src/main/resources/config/`.
Secrets (payment merchant keys, third-party app secrets, LLM API keys) go into `config/local.yml`, created from `local.yml.example`. That file is git-ignored.

The default profile is `dev` on port 8091 with the `mock` payment channel; mail, SMS and social login also default to mock implementations, so the app runs locally without any external credentials.

### 4. Build and run

```bash
mvn clean package -DskipTests
```

```bash
java -jar target/vshop-mall.jar --spring.profiles.active=dev
```

Open `http://localhost:8091/web/` for the storefront and `/web/admin/` for the admin console.

### 5. Docker

```bash
docker build -t crystallee/vshop-mall:1.0.0 .
```

```bash
docker compose -f docs/dev-ops/docker-compose-app.yml up -d
```

## Tests

```bash
mvn test -DskipTests=false
```

Unit tests cover the order and payment state machines, payment-channel routing, after-sale refunds and order-number generation.

## License

Apache License 2.0. See [NOTICE](NOTICE).
