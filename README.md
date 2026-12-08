# vshop-mall

虚拟商品商城 + AI 智能客服后端。覆盖登录鉴权、商品、下单、优惠券、多渠道支付、自动发货、物流、售后全链路，并内置基于大模型的客服 Agent，可通过工具调用查询用户订单、支付、发货、售后与优惠券。

**技术栈**：Spring Boot 4 · JDK 17 · MyBatis · MySQL · Redis (Redisson) · RabbitMQ · Spring AI · JWT · Docker Compose

## 工程结构

单模块、按技术职责分层：

```
com.crystal.vshop
├── VshopMallApplication        启动类
├── common/                     常量、错误码、异常、统一响应、ThreadLocal 用户上下文
├── config/                     Web / Redis / 线程池 / 拦截器注册等配置
├── controller/                 HTTP 接口（商品、下单、支付、售后、物流、优惠券、Agent、后台管理）
│   └── interceptor/            用户 Token / 管理员 Token 拦截器
├── listener/                   RabbitMQ 监听（支付成功 → 触发发货）
├── job/                        定时任务（超时关单 / 发货补偿 / 支付通知重试）
├── dto/                        接口出入参
├── service/                    业务服务
│   ├── auth/ product/ trade/ payment/ mail/ agent/    各业务模块的服务与策略实现
│   └── flow/                   跨模块流程编排（下单、支付回调、发货、登录、Agent 对话）
├── model/                      业务模型（{模块}/ 实体，{模块}/vo 枚举与值对象）
├── repository/                 数据访问封装（接口 + impl，负责 PO ↔ 模型转换、缓存优先、事务）
├── mapper/                     MyBatis Mapper 接口
├── entity/                     数据库 PO
└── integration/                外部系统集成
    ├── {模块}/                 集成接口（库存、码池、支付网关、短信、邮件、LLM、事件发布……）
    ├── impl/                   集成接口实现
    ├── gateway/                第三方 HTTP/SDK 客户端（支付宝、微信、虎皮椒、蓝兔、阿里云短信、快递鸟、GitHub……）
    ├── mq/                     RabbitMQ 事件发布
    └── redis/                  Redis 统一封装
```

## 核心能力

| 能力 | 实现要点 |
|------|---------|
| 下单 | 策略树编排：校验商品 → Redis Lua 原子预扣库存 → 价格计算链（原价 / 会员折扣 / 优惠券 / 运费）→ 落单（DB 条件更新权威扣减，事务内）→ 创建支付单；失败按阶段精确回补 |
| 支付 | 微信 / 支付宝 / 虎皮椒 / 蓝兔 / Mock 渠道策略路由；支付单 `merchant_order_id` 幂等；回调验签 → 支付单流转 → 订单流转 → 发布事件 |
| 最终一致 | 支付成功事件走 RabbitMQ 异步发货，MQ 不可用时同步兜底；回调全量留痕，指数退避重试；定时任务补偿已支付未发货订单与超时未支付订单 |
| 发货 | 按商品类型路由：卡密码池原子出码 / 邮件交付 / 快递 / 渠道 API / 会员权益；订单状态机断言防止重复出码 |
| 认证 | JWT 访问令牌 + Redis 白名单刷新令牌（旋转续期），登出 / 踢下线即时失效；手机号、微信公众号 / 小程序 / 开放平台、GitHub、API Token 多渠道登录 |
| AI 客服 | Spring AI 多轮工具调用循环，SSE 流式输出；工具按 Spring Bean 自动注册；输入护栏责任链；滑动窗口 / 摘要两种上下文压缩；模型配置与会话按用户隔离，会话消息序号条带锁 + 唯一索引双保险 |

## 快速开始

### 1. 环境

- JDK 17、Maven 3.9+
- MySQL 8、Redis；RabbitMQ 可选（未启用时发货走同步兜底）

中间件可用 `docs/dev-ops/docker-compose-environment.yml` 一键拉起。

### 2. 初始化数据库

```bash
mysql -uroot -p -e "CREATE DATABASE vshop_mall DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p vshop_mall < docs/dev-ops/mysql/sql/vshop_mall.sql
```

### 3. 配置

环境差异配置在 `src/main/resources/application-{dev,test,prod}.yml`，场景配置按文件拆分在 `src/main/resources/config/`。
本地私密配置（支付商户号、第三方 AppSecret、LLM API Key 等）复制 `local.yml.example` 为 `config/local.yml`，该文件已被 git 忽略。

默认 `dev` 环境，端口 8091，支付渠道 `mock`，邮件 / 短信 / 社交登录均为 mock 实现，可直接本地联调。

### 4. 构建与启动

```bash
mvn clean package -DskipTests
```

```bash
java -jar target/vshop-mall.jar --spring.profiles.active=dev
```

启动后访问 `http://localhost:8091/web/` 进入商城前端，`/web/admin/` 为运营管理端。

### 5. Docker

```bash
docker build -t crystallee/vshop-mall:1.0.0 .
```

```bash
docker compose -f docs/dev-ops/docker-compose-app.yml up -d
```

## 测试

```bash
mvn test -DskipTests=false
```

包含订单 / 支付单状态机、支付渠道路由、售后退款、下单号段生成等单元测试。

## 许可

Apache License 2.0，详见 [NOTICE](NOTICE)。
