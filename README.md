# 多模块商城平台 - 微服务实战项目

> 基于 Spring Cloud Alibaba 的微服务架构实战项目，涵盖完整的消息队列、分布式事务、搜索引擎等企业级技术栈

## 📖 项目背景

本项目是一个**二次搭建的多模块商城平台后端服务**，采用微服务架构设计，实现了完整的用户认证、内容管理、社交互动等核心功能。项目旨在深入实践企业级微服务开发中的各种技术方案和最佳实践。

### 技术栈概览

| 技术领域 | 技术选型 | 版本 |
|---------|---------|------|
| 基础框架 | Spring Boot | 2.7.x |
| 微服务框架 | Spring Cloud | 2021.0.x (Jubilee) |
| 微服务扩展 | Spring Cloud Alibaba | 2021.0.1.0 |
| 服务注册/配置 | Nacos | 1.4.2 (AP模式 + MySQL持久化) |
| 服务调用 | OpenFeign + OkHttp连接池 | - |
| 流量控制 | Sentinel | 1.8.3 (规则推送至Nacos) |
| 分布式事务 | Seata | 2.0 (AT模式 + MySQL持久化) |
| 消息队列 | RocketMQ | 4.9.2 (NameServer + Broker) |
| 搜索引擎 | Elasticsearch | 7.12.x (IK分词器 + Kibana) |
| 缓存 | Redis | 5.0 (单机RDB持久化) |
| 数据库 | MySQL | 8.x + MyBatis-Plus |
| JDK | OpenJDK | 11 |

## 📦 项目模块结构

```
store-cloud/
├── store-cloud-parent/              # 父模块（统一依赖管理）
        ├── api/               # 通信client模块（各带降级处理、拦截器）
        ├── cart-service/                 # 购物车模块（查询添加删除）
        ├── common/                 # 工具模块(拦截器、全局异常处理器、异常类、配置类、工具类)
        ├── gateway/              # 网关模块（全局过滤器）
        ├── item-service/                 # 商品模块（扣减库存）
        ├── pay-service/               # 支付模块（余额支付）
        ├── trade-service/               # 订单模块（生成订单）
        └── user-service/       # 用户模块（登陆、扣钱）
```

## 🏗️ 核心架构设计

### 注册中心与配置中心 (Nacos)

- **部署模式**：AP模式（可用性优先），配置MySQL数据源实现持久化
- **功能**：服务注册发现 + 配置管理
- **实践**：抽取各模块公共配置（MyBatis、数据源、日志）到Nacos，实现配置统一管理和实时刷新

### 服务通信 (Feign + Sentinel)

- **连接优化**：启用OkHttp连接池，提升HTTP连接复用率
- **熔断降级**：集成Sentinel，在购物车调用商品服务计算差价时实现降级处理

### 消息队列 (RocketMQ) ⭐

- **部署架构**：单NameServer + 单Broker，队列数配置为4
- **核心场景**：支付成功后异步修改订单状态
- **可靠性设计**：
  - 事务消息 + 本地事务监听器，实现支付与状态更新的最终一致性
  - 延迟消息：30分钟未支付订单自动完成
  - 消息幂等性处理：消费前先判断状态是否可消费
  - 重试机制：消费失败（异常/次数<3次）进入重试队列
  - 死信队列：超过`maxReconsumeTimes=3`次进入DLQ，方便于人工介入处理
  - 消息日志表：按阿里开发者手册设计，复合主键索引 `(consumer_group + topic + order_id)`

### 分布式事务 (Seata) ⭐

- **模式**：AT模式（自动补偿）
- **数据源**：MySQL持久化
- **应用场景**：订单创建业务（生成订单 → 生成详情单 → 扣减库存 → 清空购物车）
- **技术价值**：解决跨模块调用时的分布式事务一致性问题，避免本地事务无法回滚远程服务状态的困境

### 搜索引擎 (Elasticsearch) ⭐

- **版本**：7.12.x + IK分词器 + Kibana可视化
- **数据同步**：SpringTest中通过Java API创建索引，循环分页查询MySQL后批量Bulk写入ES
- **查询优化**：RestHighLevelClient + QueryBuilders构建动态查询，设置超时时间避免服务熔断
- **扩展实践**：人工扩展IK词库

## 🔐 安全与认证体系

### JWT + Redis 双重保障

- **Token生成**：JDK keytool生成JKS文件，RSA公私钥配合JWT签名
- **有效期策略**：
  - Token有效期：7天
  - Redis缓存有效期：30分钟
- **自动续期机制**：网关层拦截每个请求，刷新Redis过期时间为30分钟，实现"有请求即续期"
- **强制过期**：超过7天强制删除Redis缓存

### Spring Security集成

- 使用`PasswordEncoder`实现密码不可逆加密
- 全局异常处理器统一处理认证异常

### 请求参数校验

- Spring Validation框架（`@Validated` + `@NotNull` + `@Min`）
- 自定义全局异常处理器（`BindException`、`MethodArgumentNotValidException`、`NestedServletException`）
- 自定义全局上下文传递拦截器，通过`spring.factories`自动装配到各模块

## 🔧 基础设施与工具集成

### API文档 (Swagger)

- 各模块独立配置Swagger
- 注解使用：`@Api`、`@ApiOperation`、`@ApiParam`、`@ApiModel`、`@ApiModelProperty`
- 访问入口：`http://localhost:8080/swagger-ui/index.html`

### 日志系统

- Spring Boot原生Logback
- 包级日志级别控制（`com.cy.*` → DEBUG）
- 统一时间模板和日志路径

### MyBatis-Plus增强

- **枚举自动转换**：数据库存int（如用户状态），实体类使用自定义枚举 + `@EnumValue`注解
- **公共字段自动填充**

### 自定义工具

- **分页封装**：自定义分页请求/响应类，支持字段级排序（升序/降序）
- **类型转换**：BeanUtils实现PO ↔ DTO/VO批量拷贝

## 🌐 全链路调用追踪

### 请求链路设计

1. **网关过滤器**：
   - 白名单放行登录接口
   - JWT校验并自动续期
   - 用户ID放入自定义请求头透传至下游服务

2. **Common模块拦截器**：
   - 从请求头解析用户ID
   - 存入`ThreadLocal`上下文

3. **Feign拦截器**：
   - 从`ThreadLocal`获取用户ID
   - 自动注入请求头，实现全链路用户身份透传

## 🛡️ 并发安全与防重复设计 ⭐

### 双重检查锁模式

| 场景 | 防重复策略 |
|------|-----------|
| **支付单状态更新** | ① 判断待支付 → ② 扣款 → ③ MySQL `IN`语句校验状态（未支付→待支付）→ ④ 更新状态。避免重复扣款 |
| **重复提交订单** | 校验是否存在旧支付单、支付渠道是否变更、结束时间是否需更新，避免生成多个支付单 |
| **购物车添加商品** | 先判断商品是否存在 → 存在则仅更新数量 → 校验数量上限 |

## 🚀 快速开始

### 环境要求

- JDK 11+
- Maven 3.6+
- MySQL 8.x
- Redis 5.0+
- Nacos 1.4.2
- RocketMQ 4.9.2
- Elasticsearch 7.12.x + Kibana

### 启动步骤

```bash
# 1. 启动基础服务（MySQL、Redis、Nacos、RocketMQ、ES）
docker-compose up -d

# 2. 配置Nacos命名空间和数据源

# 3. 按顺序启动微服务

# 4. 访问API文档
http://localhost:8080/swagger-ui/index.html
```
---

**⭐ 如果这个项目对你有帮助，欢迎Star支持！**
