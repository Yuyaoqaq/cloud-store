# 商城项目

>基于 Spring Cloud Alibaba 构建的企业级微服务电商实战项目，针对高并发场景下的 生单、扣款、流量管控、mq消息可靠 等核心问题，提供了一套完整的微服务治理与业务落地方案。

## 项目模块结构

```
store-cloud/
├── store-cloud-parent/              # 父模块
        ├── api/               # 通信模块（熔断降级）
        ├── cart-service/                 # 购物车模块
        ├── common/                 # 工具模块
        ├── gateway/              # 网关模块（限流过滤）
        ├── item-service/                 # 商品模块
        ├── pay-service/               # 支付模块
        ├── trade-service/               # 订单模块
        └── user-service/       # 用户模块
```
## 全链路调用设计

1. **网关过滤器**：
   - Redis令牌桶限流
   - 白名单放行登录接口
   - JWT校验并自动续期
   - 用户ID放入自定义请求头透传至下游服务

3. **Common模块自动装配拦截器**：
   - 从请求头解析用户ID
   - 存入`ThreadLocal`上下文

4. **Feign通信**：
   - 集成Sentinel，实现api模块得熔断降级
   - 从`ThreadLocal`获取用户ID
   - 自动注入请求头，实现全链路用户身份透传
## 注册中心与配置中心 (Nacos)

- **部署模式**：AP模式（可用性优先），配置MySQL数据源实现持久化
- **功能**：服务注册发现 + 配置管理
- **实践**：抽取各模块公共配置（MyBatis、数据源、日志）到Nacos，实现配置统一管理和实时刷新

## 消息队列 (RocketMQ)💕💕💕✨✨✨

- **部署架构**：单NameServer + 单Broker，队列数配置为4
- **核心场景**：解耦、削峰、异步、延迟订单自动关闭
- **可靠性设计**：
  - 消息丢失：（1）事务消息：通过本地事务监听器保证收到 Broker 的 Ack 确认才认为发送成功。（2）重试机制：消费失败（异常/次数<3次）进入重试队列。（3）死信消费：超过`maxReconsumeTimes=3`次进入DLQ，方便于人工介入处理
  - 重复消费：设计消息日志表，按阿里开发者手册设计，复合主键索引 `(consumer_group + topic + order_id)`。针对生产者：消费前先判断状态是否可消费。
  - 消息堆积：我设计并落地了分级消费引擎，通过Topic隔离将快慢业务解耦；基于消费者 Rebalance 机制，设计弹性扩缩容策略；同时配置了熔断降级开关，在极端流量下优先保障核心链路，确保系统整体的高可用。

## 分布式事务 (Seata)

- **模式**：AT模式（自动补偿）
- **数据源**：MySQL持久化
- **应用场景**：订单创建业务（生成订单 → 生成详情单 → 扣减库存 → 清空购物车）
- **技术价值**：解决跨模块调用时的分布式事务一致性问题，避免本地事务无法回滚远程服务状态的困境

## 搜索引擎 (Elasticsearch)

- **版本**：7.12.x + IK分词器 + Kibana可视化
- **数据同步**：SpringTest中通过Java API创建索引，循环分页查询MySQL后批量Bulk写入ES
- **查询优化**：RestHighLevelClient + QueryBuilders构建动态查询，设置超时时间避免服务熔断
- **扩展实践**：人工扩展IK词库

## 并发安全与防重复设计
1. **redis + Token**

| 场景 | 防重防抖策略 |
|------|-----------|
| **重复下单** | ① 选择地址跳转时生成token → ② 跳转到下单页面create前借助LUA脚本执行“查+删”的原子操作 |

2. **双重检查锁模式**

| 场景 | 防重复策略 |
|------|-----------|
| **扣款** | ① 判断状态是否待支付 → ② 扣款 → ③ MySQL `IN`语句校验状态（未支付→待支付）→ ④ 更新状态。避免重复扣款 |
| **再支付** | 校验是否存在旧支付单、支付渠道是否变更、结束时间是否需更新，避免生成多个支付单 |
| **添加购物车** | 先判断商品是否存在 → 存在则仅更新数量 → 校验数量上限 |


## 🔧 基础设施与工具集成

### JWT + Redis 双重保障

- **Token生成**：JDK keytool生成JKS文件，RSA公私钥配合JWT签名
- **有效期策略**：
  - Token有效期：7天
  - Redis缓存有效期：30分钟
- **自动续期机制**：网关层拦截每个请求，刷新Redis过期时间为30分钟，实现"有请求即续期"
- **强制过期**：超过7天强制删除Redis缓存

### Spring Security/Spring Validation框架集成

- 使用`PasswordEncoder`实现密码不可逆加密
- 全局异常处理器统一处理认证异常
- 自定义全局异常处理器（`BindException`、`MethodArgumentNotValidException`、`NestedServletException`）
- 自定义全局上下文传递拦截器，通过`spring.factories`自动装配到各模块

### API文档 (Swagger)

- 各模块独立配置Swagger
- 注解使用：`@Api`、`@ApiOperation`、`@ApiParam`、`@ApiModel`、`@ApiModelProperty`
- 访问入口：`http://localhost:8080/swagger-ui/index.html`

### 日志系统

- Spring Boot原生Logback
- 包级日志级别控制（`com.cy.*` → DEBUG）
- 统一时间模板和日志路径

## 🚀 快速开始

### 启动步骤

```bash
# 1. 启动基础服务（MySQL、Redis、Nacos、Sentinel、RocketMQ、ES）
docker-compose up -d

# 2. 配置Nacos命名空间和数据源

# 3. 按顺序启动微服务

# 4. 访问API文档
http://localhost:8080/swagger-ui/index.html
```
---

**如果这个项目对你有帮助，欢迎Star支持！**
