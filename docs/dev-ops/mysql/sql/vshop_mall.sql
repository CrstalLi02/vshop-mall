# ************************************************************
# Sequel Ace SQL dump
# 版本号： 20094
#
# https://sequel-ace.com/
# https://github.com/Sequel-Ace/Sequel-Ace
#
# 主机: 127.0.0.1 (MySQL 8.0.42)
# 数据库: vshop_mall
# 生成时间: 2026-12-06 00:50:12 +0000
# ************************************************************


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
SET NAMES utf8mb4;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE='NO_AUTO_VALUE_ON_ZERO', SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

CREATE database if NOT EXISTS `vshop_mall` default character set utf8mb4 collate utf8mb4_0900_ai_ci;
use `vshop_mall`;

# 转储表 admin_user
# ------------------------------------------------------------

DROP TABLE IF EXISTS `admin_user`;

CREATE TABLE `admin_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `username` varchar(64) NOT NULL COMMENT '登录名（唯一）',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 密文',
  `nickname` varchar(64) DEFAULT NULL COMMENT '显示昵称',
  `status` varchar(16) NOT NULL DEFAULT 'ENABLE' COMMENT '状态：ENABLE/DISABLE',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理后台账号表（账号密码登录）';

LOCK TABLES `admin_user` WRITE;
/*!40000 ALTER TABLE `admin_user` DISABLE KEYS */;

INSERT INTO `admin_user` (`id`, `username`, `password`, `nickname`, `status`, `create_time`, `update_time`)
VALUES
	(1,'admin','$2y$10$mU609uGRUt8sqJJCupJIxOJZKnXdArpo7yMW/W8dJtwHDpp2kWWOy','运营管理员','ENABLE','2026-12-05 16:03:54','2026-12-05 16:03:54');

/*!40000 ALTER TABLE `admin_user` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 agent_model_config
# ------------------------------------------------------------

DROP TABLE IF EXISTS `agent_model_config`;

CREATE TABLE `agent_model_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_name` varchar(64) NOT NULL COMMENT '配置名称',
  `user_id` varchar(64) NOT NULL COMMENT '所属用户，支持每人自定义',
  `protocol_type` varchar(16) NOT NULL DEFAULT 'openai' COMMENT '协议类型：openai/anthropic/ollama',
  `base_url` varchar(256) NOT NULL COMMENT 'api baseUrl（OpenAI 兼容端点）',
  `api_key` varchar(256) NOT NULL COMMENT '密钥（生产环境建议加密存储）',
  `model_name` varchar(64) NOT NULL COMMENT '模型名，如 glm-4.7、deepseek-chat',
  `temperature` decimal(3,2) DEFAULT '0.70' COMMENT '默认温度',
  `max_tokens` int DEFAULT '4096' COMMENT '单次最大 token',
  `status` varchar(8) NOT NULL DEFAULT 'enable' COMMENT 'enable/disable',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent 模型配置';

LOCK TABLES `agent_model_config` WRITE;
/*!40000 ALTER TABLE `agent_model_config` DISABLE KEYS */;


/*!40000 ALTER TABLE `agent_model_config` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 agent_session
# ------------------------------------------------------------

DROP TABLE IF EXISTS `agent_session`;

CREATE TABLE `agent_session` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `session_id` varchar(64) NOT NULL COMMENT '会话ID',
  `user_id` varchar(64) NOT NULL COMMENT '用户ID',
  `title` varchar(128) DEFAULT NULL COMMENT '会话标题（首条消息截取）',
  `model_config_id` bigint NOT NULL COMMENT '本会话绑定的模型配置',
  `status` varchar(8) NOT NULL DEFAULT 'active' COMMENT 'active/closed',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent 会话';

LOCK TABLES `agent_session` WRITE;
/*!40000 ALTER TABLE `agent_session` DISABLE KEYS */;


/*!40000 ALTER TABLE `agent_session` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 agent_session_message
# ------------------------------------------------------------

DROP TABLE IF EXISTS `agent_session_message`;

CREATE TABLE `agent_session_message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `session_id` varchar(64) NOT NULL COMMENT '会话ID',
  `seq` int NOT NULL COMMENT '会话内顺序号',
  `role` varchar(16) NOT NULL COMMENT 'user/assistant',
  `content` text COMMENT '消息内容',
  `model_name` varchar(64) DEFAULT NULL COMMENT 'assistant 消息的生成模型',
  `tokens` bigint DEFAULT '0' COMMENT '该轮 token 消耗',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_seq` (`session_id`,`seq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent 会话消息';

LOCK TABLES `agent_session_message` WRITE;
/*!40000 ALTER TABLE `agent_session_message` DISABLE KEYS */;


/*!40000 ALTER TABLE `agent_session_message` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 auth_login_log
# ------------------------------------------------------------

DROP TABLE IF EXISTS `auth_login_log`;

CREATE TABLE `auth_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `user_id` varchar(64) DEFAULT NULL COMMENT '业务用户ID（登录失败时可能为空）',
  `username` varchar(128) DEFAULT NULL COMMENT '登录名 / 手机号（尝试标识）',
  `login_type` varchar(32) NOT NULL COMMENT '登录方式：password/sms/social_wechat/qrcode',
  `ip` varchar(64) DEFAULT NULL COMMENT '客户端 IP',
  `result` varchar(16) NOT NULL COMMENT '结果：SUCCESS/FAIL',
  `fail_reason` varchar(128) DEFAULT NULL COMMENT '失败原因',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志表';

LOCK TABLES `auth_login_log` WRITE;
/*!40000 ALTER TABLE `auth_login_log` DISABLE KEYS */;


/*!40000 ALTER TABLE `auth_login_log` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 coupon
# ------------------------------------------------------------

DROP TABLE IF EXISTS `coupon`;

CREATE TABLE `coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '券 ID',
  `coupon_name` varchar(64) NOT NULL COMMENT '券名称',
  `deduct_amount` int NOT NULL COMMENT '抵扣金额（分）',
  `min_spend` int NOT NULL DEFAULT '0' COMMENT '使用门槛（分，0=无门槛）',
  `total_count` int NOT NULL COMMENT '发放总量',
  `issued_count` int NOT NULL DEFAULT '0' COMMENT '已发放数量',
  `valid_start` datetime NOT NULL COMMENT '生效时间',
  `valid_end` datetime NOT NULL COMMENT '失效时间',
  `status` varchar(16) NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE 发放中 / DISABLE 停发',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券（满减）';

LOCK TABLES `coupon` WRITE;
/*!40000 ALTER TABLE `coupon` DISABLE KEYS */;

INSERT INTO `coupon` (`id`, `coupon_name`, `deduct_amount`, `min_spend`, `total_count`, `issued_count`, `valid_start`, `valid_end`, `status`, `create_time`, `update_time`)
VALUES
	(1,'新人立减券',1000,0,100,3,'2026-01-01 00:00:00','2027-01-01 00:00:00','ENABLE','2026-11-28 19:08:31','2026-11-28 22:47:41'),
	(2,'满50减5券',500,5000,200,2,'2026-01-01 00:00:00','2027-01-01 00:00:00','ENABLE','2026-11-28 19:08:31','2026-11-28 21:41:25'),
	(3,'新人立减券',1000,0,200,0,'2026-11-01 00:00:00','2026-12-31 23:59:59','ENABLE','2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(4,'满 99 减 15',1500,9900,100,1,'2026-11-01 00:00:00','2026-12-31 23:59:59','ENABLE','2026-11-28 21:27:17','2026-11-28 21:53:53'),
	(5,'满 299 减 50',5000,29900,50,0,'2026-11-01 00:00:00','2026-12-31 23:59:59','ENABLE','2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(6,'API 包专用券',800,1990,300,1,'2026-11-01 00:00:00','2026-12-31 23:59:59','ENABLE','2026-11-28 21:27:17','2026-11-28 21:41:25');

/*!40000 ALTER TABLE `coupon` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 pay_notify_task
# ------------------------------------------------------------

DROP TABLE IF EXISTS `pay_notify_task`;

CREATE TABLE `pay_notify_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `channel_code` varchar(16) NOT NULL COMMENT '渠道编码（mock/wechat/alipay）',
  `payload` text COMMENT '回调原始报文',
  `headers` text COMMENT '回调 HTTP 头 JSON（微信 V3 验签材料）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待处理/重试 1成功 2失败放弃',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT '已重试次数',
  `next_retry_time` datetime DEFAULT NULL COMMENT '下次重试时间',
  `error_msg` varchar(512) DEFAULT NULL COMMENT '最近失败原因',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（首次回调时间）',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_next_retry` (`status`,`next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付通知留痕与重试任务表';

LOCK TABLES `pay_notify_task` WRITE;
/*!40000 ALTER TABLE `pay_notify_task` DISABLE KEYS */;


/*!40000 ALTER TABLE `pay_notify_task` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 payment_order
# ------------------------------------------------------------

DROP TABLE IF EXISTS `payment_order`;

CREATE TABLE `payment_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `merchant_order_id` varchar(64) NOT NULL COMMENT '商户单号（= 订单号，幂等键）',
  `user_id` varchar(64) NOT NULL COMMENT '业务侧用户',
  `amount` int NOT NULL COMMENT '支付金额（分）',
  `channel_code` varchar(32) NOT NULL COMMENT '渠道编码：mock/wechat/alipay',
  `status` int NOT NULL DEFAULT '0' COMMENT '状态：0 待支付/10 支付成功/20 已退款/30 已关闭',
  `channel_trade_no` varchar(64) DEFAULT NULL COMMENT '渠道交易号',
  `prepay_info` varchar(128) DEFAULT NULL COMMENT '渠道预支付参数',
  `expire_time` datetime DEFAULT NULL COMMENT '支付过期时间',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_merchant_order_id` (`merchant_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一支付单表';

LOCK TABLES `payment_order` WRITE;
/*!40000 ALTER TABLE `payment_order` DISABLE KEYS */;


/*!40000 ALTER TABLE `payment_order` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 product
# ------------------------------------------------------------

DROP TABLE IF EXISTS `product`;

CREATE TABLE `product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `product_name` varchar(64) NOT NULL COMMENT '商品名称',
  `description` varchar(256) DEFAULT NULL COMMENT '商品描述',
  `delivery_type` varchar(32) NOT NULL COMMENT '默认发货类型：virtual_code/virtual_rights/express',
  `status` varchar(16) NOT NULL DEFAULT 'ON_SHELF' COMMENT '状态：ON_SHELF/OFF_SHELF',
  `source_type` varchar(32) NOT NULL DEFAULT 'local' COMMENT '对接来源：local本地直建/api_token外部API售卖服务',
  `out_no` varchar(64) DEFAULT NULL COMMENT '外部商品唯一标识（幂等键，本地直建 NULL）',
  `ext_json` text COMMENT '商品级扩展信息 JSON（对接策略自解释，如 api_token 的 {"expiredTime":秒级时间戳}）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `sale_channel` varchar(32) NOT NULL DEFAULT 'default' COMMENT '销售平台渠道（一级渠道值，对接系统分配唯一值；default=未分配）',
  `refundable` tinyint NOT NULL DEFAULT '1' COMMENT '是否支持退款：0不支持 1支持',
  `refund_days` int NOT NULL DEFAULT '7' COMMENT '退款时限（支付后 N 天内可退，0=不限）',
  `refund_mode` varchar(16) NOT NULL DEFAULT 'auto' COMMENT '退款方式：auto自动退款 audit管理员审批',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_source_out_no` (`source_type`,`out_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';

LOCK TABLES `product` WRITE;
/*!40000 ALTER TABLE `product` DISABLE KEYS */;

INSERT INTO `product` (`id`, `product_name`, `description`, `delivery_type`, `status`, `source_type`, `out_no`, `ext_json`, `create_time`, `update_time`, `sale_channel`, `refundable`, `refund_days`, `refund_mode`)
VALUES
	(1,'星球年度会员','知识星球一年期会员（虚拟商品自动发货）','virtual_code','ON_SHELF','local',NULL,NULL,'2026-11-28 16:07:44','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(2,'外部 API 会员','通过外部渠道 API 交付的会员商品','channel_api','ON_SHELF','local',NULL,NULL,'2026-11-28 18:44:53','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(3,'AI 编程实战营（年卡）','跟随Crystal一年期 AI 编程训练，涵盖大模型应用、Agent 开发与工程实战','virtual_rights','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(4,'SDD 领域驱动设计专栏','Crystal手写领域驱动设计框架全套电子专栏，含完整源码与章节练习','virtual_code','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(5,'AI 助手 API 调用包','大模型 API 调用量包，购买后系统自动开通 10万/100万 tokens 额度','channel_api','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(6,'云服务器代金券包','云厂商服务器代金券礼包，支付成功自动出码兑换','virtual_code','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(7,'大模型应用开发训练营','21 天大模型应用开发训练营，含 RAG / Function Calling / MCP 实战','virtual_rights','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(8,'程序员周边·贴纸礼包','VShop 品牌周边贴纸礼包（实物快递），拍下 48 小时内发货','express','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(9,'AI Agent 框架源码刻录盘','收藏版 U 盘，预装全部框架源码与文档（实物快递）','express','ON_SHELF','local',NULL,NULL,'2026-11-28 21:27:17','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(10,'电子书《SDD 实战讲义》','PDF 电子书，支付后自动发送下载链接至您的邮箱','email','ON_SHELF','local',NULL,NULL,'2026-12-05 14:04:41','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(11,'电子书《SDD 实战讲义·文件版》','管理后台上传的 PDF 电子书，支付后自动发送下载链接至您的邮箱','email','ON_SHELF','local',NULL,NULL,'2026-12-05 14:25:06','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(12,'E2E测试电子书·渐进式源码实践','E2E 全链路验证商品','email','ON_SHELF','local',NULL,NULL,'2026-12-05 15:38:17','2026-12-05 23:08:16','vshop',1,7,'auto'),
	(13,'新人体验 · Java 面试高频考点手册','0.01 元体验价，支付后自动发送至邮箱（含下载链接，7 天有效）','email','ON_SHELF','local',NULL,NULL,'2026-12-05 16:15:59','2026-12-05 21:39:32','vshop',1,7,'auto'),
	(14,'新人体验 · SpringBoot 脚手架源码笔记','0.01 元体验价，支付后自动发送至邮箱（含下载链接，7 天有效）','email','ON_SHELF','local',NULL,NULL,'2026-12-05 16:15:59','2026-12-05 23:09:52','vshop',0,7,'auto');

/*!40000 ALTER TABLE `product` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 product_channel
# ------------------------------------------------------------

DROP TABLE IF EXISTS `product_channel`;

CREATE TABLE `product_channel` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `sku_id` bigint NOT NULL COMMENT '关联商品 SKU',
  `channel_name` varchar(64) NOT NULL COMMENT '渠道名称（如：某会员 API）',
  `api_url` varchar(256) NOT NULL COMMENT '渠道交付 API 地址（POST）',
  `app_id` varchar(64) DEFAULT NULL COMMENT '渠道应用 ID（请求头 X-App-Id）',
  `app_token` varchar(256) DEFAULT NULL COMMENT '渠道凭据（请求头 X-App-Token）',
  `ext_json` text COMMENT '扩展配置 JSON（预留：超时/重试/参数模板）',
  `status` varchar(16) NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE 启用 / DISABLE 停用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='API 渠道商品配置表';

LOCK TABLES `product_channel` WRITE;
/*!40000 ALTER TABLE `product_channel` DISABLE KEYS */;

INSERT INTO `product_channel` (`id`, `sku_id`, `channel_name`, `api_url`, `app_id`, `app_token`, `ext_json`, `status`, `create_time`, `update_time`)
VALUES
	(1,2,'演示会员渠道','http://127.0.0.1:18080/deliver','xfg-demo-app','demo-token-123',NULL,'ENABLE','2026-11-28 18:46:18','2026-11-28 18:46:18');

/*!40000 ALTER TABLE `product_channel` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 product_file
# ------------------------------------------------------------

DROP TABLE IF EXISTS `product_file`;

CREATE TABLE `product_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `file_no` varchar(64) NOT NULL COMMENT '文件业务号（F 号段，唯一）',
  `original_name` varchar(255) NOT NULL COMMENT '原始文件名（下载时回显）',
  `storage_name` varchar(255) NOT NULL COMMENT '存储文件名（磁盘落盘名，含扩展名）',
  `content_type` varchar(128) DEFAULT NULL COMMENT 'MIME 类型',
  `file_size` bigint NOT NULL DEFAULT '0' COMMENT '文件大小（字节）',
  `status` varchar(16) NOT NULL DEFAULT 'ENABLE' COMMENT '状态：ENABLE/DISABLE',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_no` (`file_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品交付物文件表（EMAIL 文件商品）';

LOCK TABLES `product_file` WRITE;
/*!40000 ALTER TABLE `product_file` DISABLE KEYS */;


/*!40000 ALTER TABLE `product_file` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 product_sku
# ------------------------------------------------------------

DROP TABLE IF EXISTS `product_sku`;

CREATE TABLE `product_sku` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `product_id` bigint NOT NULL COMMENT '所属商品 ID',
  `sku_name` varchar(64) NOT NULL COMMENT '规格名称',
  `price` int NOT NULL COMMENT '售价（分）',
  `market_price` int DEFAULT NULL COMMENT '市场价（分）',
  `stock` int NOT NULL DEFAULT '0' COMMENT '库存',
  `sales` int NOT NULL DEFAULT '0' COMMENT '累计销量',
  `delivery_type` varchar(32) NOT NULL COMMENT '发货类型（SKU 可覆盖）',
  `ext_json` text COMMENT 'SKU 级扩展信息 JSON（对接策略自解释，如 api_token 的 {"remainQuota":500000,"unlimitedQuota":false}）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SKU 表';

LOCK TABLES `product_sku` WRITE;
/*!40000 ALTER TABLE `product_sku` DISABLE KEYS */;

INSERT INTO `product_sku` (`id`, `product_id`, `sku_name`, `price`, `market_price`, `stock`, `sales`, `delivery_type`, `ext_json`, `create_time`, `update_time`)
VALUES
	(1,1,'标准版',9900,19900,81,26,'virtual_code',NULL,'2026-11-28 16:07:44','2026-12-05 14:26:03'),
	(2,2,'API 版',6600,9900,48,3,'channel_api',NULL,'2026-11-28 18:44:53','2026-11-28 21:54:59'),
	(3,3,'标准版·年卡',299000,399000,200,36,'virtual_rights',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(4,3,'尊享版·年卡+1v1',499000,599000,100,12,'virtual_rights',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(5,4,'电子专栏·全三部',9900,12900,499,157,'virtual_code',NULL,'2026-11-28 21:27:17','2026-11-28 21:43:58'),
	(6,4,'专栏+源码仓库',15900,19900,300,42,'virtual_code',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(7,5,'基础包·10万 tokens',1990,2990,1000,208,'channel_api',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(8,5,'专业包·100万 tokens',9900,12900,500,63,'channel_api',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(9,6,'¥50 代金券包',4800,5000,300,77,'virtual_code',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(10,7,'训练营·早鸟价',19900,29900,80,25,'virtual_rights',NULL,'2026-11-28 21:27:17','2026-11-28 21:27:17'),
	(11,8,'经典款贴纸礼包',1290,1990,198,91,'express',NULL,'2026-11-28 21:27:17','2026-11-28 21:54:04'),
	(12,9,'收藏版 U 盘 64G',8900,9900,149,25,'express',NULL,'2026-11-28 21:27:17','2026-12-05 14:25:00'),
	(13,10,'PDF 电子书（普通版）',1900,2900,999,1,'email','{\"mailSubject\":\"您的电子书已发货（订单 {orderNo}）\",\"mailContent\":\"感谢购买《{skuName}》。\n\n下载链接：https://example.com/ebook/sdd-practice.pdf?orderNo={orderNo}\n\n订单号：{orderNo}\n\n如有问题请联系客服。\"}','2026-12-05 14:04:41','2026-12-05 14:06:16'),
	(14,11,'PDF 电子书',1990,2990,496,4,'email','{\"fileName\":\"demo-ebook.pdf\",\"mailSubject\":\"您的商品已发货（订单 {orderNo}）\",\"fileNo\":\"F2026120592C67B61\",\"mailContent\":\"感谢购买《{skuName}》。\\n\\n下载链接（7 天内有效）：{downloadUrl}\\n\\n订单号：{orderNo}\\n\\n如有问题请联系客服。\"}','2026-12-05 14:25:06','2026-12-05 14:39:05'),
	(15,12,'PDF 版',2990,5990,46,4,'email','{\"fileName\":\"vshop-e2e-ebook.pdf\",\"mailSubject\":\"您的商品已发货（订单 {orderNo}）\",\"fileNo\":\"F202612055394F3DC\",\"mailContent\":\"感谢购买《{skuName}》。\\n\\n下载链接（7 天内有效）：{downloadUrl}\\n\\n订单号：{orderNo}\\n\\n如有问题请联系客服。\"}','2026-12-05 15:38:17','2026-12-05 23:08:15'),
	(16,13,'PDF 版',1,1990,99,6,'email','{\"fileName\":\"vshop-e2e-ebook.pdf\",\"mailSubject\":\"您的商品已发货（订单 {orderNo}）\",\"fileNo\":\"F202612055394F3DC\",\"mailContent\":\"感谢购买《{skuName}》。\\n\\n下载链接（7 天内有效）：{downloadUrl}\\n\\n订单号：{orderNo}\\n\\n如有问题请联系客服。\"}','2026-12-05 16:15:59','2026-12-05 17:55:00'),
	(17,14,'PDF 版',1,2990,96,7,'email','{\"fileName\":\"vshop-e2e-ebook.pdf\",\"mailSubject\":\"您的商品已发货（订单 {orderNo}）\",\"fileNo\":\"F202612055394F3DC\",\"mailContent\":\"感谢购买《{skuName}》。\\n\\n下载链接（7 天内有效）：{downloadUrl}\\n\\n订单号：{orderNo}\\n\\n如有问题请联系客服。\"}','2026-12-05 16:15:59','2026-12-05 23:10:36');

/*!40000 ALTER TABLE `product_sku` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_address
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_address`;

CREATE TABLE `trade_address` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `address_no` varchar(32) NOT NULL COMMENT '地址编号（幂等键，ADR 前缀号段）',
  `user_id` varchar(64) NOT NULL COMMENT '归属用户',
  `receiver` varchar(64) NOT NULL COMMENT '收件人',
  `phone` varchar(20) NOT NULL COMMENT '联系电话',
  `province` varchar(32) NOT NULL COMMENT '省',
  `city` varchar(32) NOT NULL COMMENT '市',
  `region` varchar(32) DEFAULT NULL COMMENT '区/县',
  `detail_address` varchar(255) NOT NULL COMMENT '详细地址',
  `email` varchar(128) DEFAULT NULL COMMENT '收件邮箱（变更需邮箱验证码校验）',
  `is_default` tinyint NOT NULL DEFAULT '0' COMMENT '默认地址 1/0（每用户至多一个）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_address_no` (`address_no`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收货地址';

LOCK TABLES `trade_address` WRITE;
/*!40000 ALTER TABLE `trade_address` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_address` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_aftersale
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_aftersale`;

CREATE TABLE `trade_aftersale` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `after_sale_no` varchar(32) NOT NULL COMMENT '售后单号（幂等键）',
  `order_no` varchar(32) NOT NULL COMMENT '关联订单号',
  `user_id` varchar(64) NOT NULL COMMENT '申请用户',
  `refund_amount` int NOT NULL COMMENT '退款金额（分）',
  `reason` varchar(256) DEFAULT NULL COMMENT '退款原因',
  `status` tinyint NOT NULL DEFAULT '10' COMMENT '5待审核 10申请中 15退款中 20已退款 30退款失败 40已拒绝',
  `refund_no` varchar(64) DEFAULT NULL COMMENT '渠道退款单号',
  `fail_reason` varchar(512) DEFAULT NULL COMMENT '失败原因',
  `refund_time` datetime DEFAULT NULL COMMENT '退款完成时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_after_sale_no` (`after_sale_no`),
  KEY `idx_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易售后单（仅退款）';

LOCK TABLES `trade_aftersale` WRITE;
/*!40000 ALTER TABLE `trade_aftersale` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_aftersale` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_code_pool
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_code_pool`;

CREATE TABLE `trade_code_pool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `code` varchar(64) NOT NULL COMMENT '兑换码',
  `status` varchar(16) NOT NULL DEFAULT 'UNUSED' COMMENT '状态：UNUSED/USED',
  `order_id` bigint DEFAULT NULL COMMENT '占用订单 ID',
  `take_time` datetime DEFAULT NULL COMMENT '出码时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='兑换码码池表';

LOCK TABLES `trade_code_pool` WRITE;
/*!40000 ALTER TABLE `trade_code_pool` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_code_pool` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_delivery
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_delivery`;

CREATE TABLE `trade_delivery` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `order_id` bigint NOT NULL COMMENT '订单 ID',
  `delivery_type` varchar(32) NOT NULL COMMENT '发货类型',
  `delivery_content` varchar(128) NOT NULL COMMENT '发货产物（兑换码/权益凭证/物流单号）',
  `status` varchar(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态：SUCCESS/FAILED',
  `deliver_time` datetime NOT NULL COMMENT '发货时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='发货记录表';

LOCK TABLES `trade_delivery` WRITE;
/*!40000 ALTER TABLE `trade_delivery` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_delivery` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_order
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_order`;

CREATE TABLE `trade_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `order_no` varchar(32) NOT NULL COMMENT '业务订单号',
  `user_id` varchar(64) NOT NULL COMMENT '下单用户',
  `status` int NOT NULL DEFAULT '10' COMMENT '状态：10 待支付/20 已支付/30 已发货/40 已完成/50 已取消/60 超时关闭',
  `product_count` int NOT NULL COMMENT '商品总件数',
  `total_price` int NOT NULL COMMENT '商品总价（分）',
  `discount_price` int NOT NULL DEFAULT '0' COMMENT '优惠总额（分）',
  `coupon_id` bigint DEFAULT NULL COMMENT '优惠券 ID（优惠快照）',
  `coupon_amount` int NOT NULL DEFAULT '0' COMMENT '券抵扣金额（分）',
  `pay_price` int NOT NULL COMMENT '应付总额（分）',
  `pay_channel_code` varchar(32) DEFAULT NULL COMMENT '支付渠道编码',
  `pay_merchant_order_id` varchar(64) DEFAULT NULL COMMENT '关联支付商户单号',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `delivery_type` varchar(32) NOT NULL COMMENT '发货类型',
  `receiver_name` varchar(64) DEFAULT NULL COMMENT '收件人快照（实物发货，虚拟商品为 NULL）',
  `receiver_phone` varchar(20) DEFAULT NULL COMMENT '收件电话快照（实物发货）',
  `receiver_address` varchar(255) DEFAULT NULL COMMENT '收货地址快照（实物发货）',
  `receiver_email` varchar(128) DEFAULT NULL COMMENT '收件邮箱快照（EMAIL 商品交付邮件送达地址）',
  `delivery_time` datetime DEFAULT NULL COMMENT '发货时间',
  `close_time` datetime DEFAULT NULL COMMENT '取消/关闭时间',
  `remark` varchar(256) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易订单表';

LOCK TABLES `trade_order` WRITE;
/*!40000 ALTER TABLE `trade_order` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_order` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_order_item
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_order_item`;

CREATE TABLE `trade_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `order_id` bigint NOT NULL COMMENT '订单 ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_name` varchar(64) NOT NULL COMMENT 'SKU 名称快照',
  `count` int NOT NULL COMMENT '购买数量',
  `unit_price` int NOT NULL COMMENT '下单时单价快照（分）',
  `discount_price` int NOT NULL DEFAULT '0' COMMENT '子单优惠分摊（分）',
  `pay_price` int NOT NULL COMMENT '子单应付金额（分）',
  `ext_json` text COMMENT 'SKU 扩展信息快照（EMAIL 邮件模板等）',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单子单表';

LOCK TABLES `trade_order_item` WRITE;
/*!40000 ALTER TABLE `trade_order_item` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_order_item` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 trade_order_log
# ------------------------------------------------------------

DROP TABLE IF EXISTS `trade_order_log`;

CREATE TABLE `trade_order_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `order_id` bigint NOT NULL COMMENT '订单 ID',
  `from_status` int DEFAULT NULL COMMENT '前置状态（首笔为 NULL）',
  `to_status` int NOT NULL COMMENT '目标状态',
  `operator` varchar(64) NOT NULL COMMENT '操作人（用户/SYSTEM/CHANNEL:xxx）',
  `event` varchar(32) NOT NULL COMMENT '事件描述',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '流转时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单状态流转日志表';

LOCK TABLES `trade_order_log` WRITE;
/*!40000 ALTER TABLE `trade_order_log` DISABLE KEYS */;


/*!40000 ALTER TABLE `trade_order_log` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 user
# ------------------------------------------------------------

DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `user_id` varchar(64) NOT NULL COMMENT '业务用户ID',
  `username` varchar(64) NOT NULL COMMENT '登录名',
  `password` varchar(100) DEFAULT NULL COMMENT '登录密码（BCrypt 密文）',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `nickname` varchar(64) DEFAULT NULL COMMENT '昵称',
  `status` varchar(16) NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL/DISABLED/LOCKED',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

LOCK TABLES `user` WRITE;
/*!40000 ALTER TABLE `user` DISABLE KEYS */;


/*!40000 ALTER TABLE `user` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 user_coupon
# ------------------------------------------------------------

DROP TABLE IF EXISTS `user_coupon`;

CREATE TABLE `user_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户券 ID',
  `user_id` varchar(64) NOT NULL COMMENT '持有人',
  `coupon_id` bigint NOT NULL COMMENT '券 ID',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0未使用 1已使用 2已过期',
  `receive_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `use_time` datetime DEFAULT NULL COMMENT '核销时间',
  `used_order_no` varchar(32) DEFAULT NULL COMMENT '核销订单号（优惠快照关联）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_coupon` (`user_id`,`coupon_id`),
  KEY `idx_user_id` (`user_id`,`status`),
  KEY `idx_coupon_id` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户优惠券';

LOCK TABLES `user_coupon` WRITE;
/*!40000 ALTER TABLE `user_coupon` DISABLE KEYS */;


/*!40000 ALTER TABLE `user_coupon` ENABLE KEYS */;
UNLOCK TABLES;


# 转储表 user_social_binding
# ------------------------------------------------------------

DROP TABLE IF EXISTS `user_social_binding`;

CREATE TABLE `user_social_binding` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `user_id` varchar(64) NOT NULL COMMENT '业务用户ID',
  `platform` varchar(32) NOT NULL COMMENT '平台：WECHAT_MP/WECHAT_MINI/...',
  `open_id` varchar(128) NOT NULL COMMENT '平台内唯一标识',
  `union_id` varchar(128) DEFAULT NULL COMMENT '平台 UnionID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_openid` (`platform`,`open_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社交账号绑定表';

LOCK TABLES `user_social_binding` WRITE;
/*!40000 ALTER TABLE `user_social_binding` DISABLE KEYS */;


/*!40000 ALTER TABLE `user_social_binding` ENABLE KEYS */;
UNLOCK TABLES;



/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
