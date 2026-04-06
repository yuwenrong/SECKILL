# 秒杀系统

高并发秒杀系统 demo，基于 Spring Boot 3.2.0 + Redis + RocketMQ + Redisson 实现。

## 技术栈

- **Spring Boot 3.2.0** - 核心框架
- **Redis** - 库存缓存、分布式锁、防重复抢购
- **RocketMQ** - 异步消息队列，订单异步处理
- **Redisson** - 分布式锁
- **Sentinel** - 限流（暂未兼容 Spring Boot 3）
- **MySQL + JPA** - 持久化存储
- **Lombok** - 简化代码

## 核心特性

1. **Redis 预减库存** - 活动开始前将库存预热到 Redis，减轻数据库压力
2. **Lua 脚本原子操作** - 保证库存扣减的原子性，防止超卖
3. **分布式锁** - 订单创建时使用 Redisson 分布式锁保证幂等性
4. **MQ 异步下单** - 秒杀成功后发送消息，异步创建订单
5. **防重复抢购** - 使用 Redis Set 记录已抢购用户

## 快速开始

### 1. 启动依赖服务

```bash
# 使用 Docker Compose 启动 MySQL、Redis、RocketMQ
docker-compose up -d
```

### 2. 编译项目

```bash
mvn clean compile
```

### 3. 打包运行

```bash
mvn clean package
java -jar target/seckill-demo-1.0.0.jar
```

### 4. 访问测试页面

```
http://localhost:8080/test.html
```

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/seckill/start` | POST | 发起秒杀 |
| `/api/seckill/init/{activityId}` | POST | 初始化库存到 Redis |
| `/api/seckill/activity/status` | POST | 更新活动状态 |

### 秒杀请求示例

```json
{
  "activityId": 1,
  "userId": 1001
}
```

## 项目结构

```
seckill-demo
├── src/main/java/com/seckill/
│   ├── config/          # 配置类
│   ├── controller/      # REST API
│   ├── dto/            # 数据传输对象
│   ├── entity/         # 实体类
│   ├── mq/             # RocketMQ 消息生产/消费
│   ├── repository/     # 数据访问层
│   └── service/        # 业务逻辑
├── src/main/resources/
│   ├── application.yml # 配置文件
│   ├── schema.sql      # 数据库表结构
│   └── static/test.html # 测试页面
├── docker-compose.yml  # Docker 编排
└── pom.xml            # Maven 配置
```

## 配置说明

主要配置项在 `application.yml` 中：

- Redis 连接配置
- RocketMQ 生产者/消费者配置
- 数据库连接配置

## 压测建议

可使用 JMeter 进行压测，脚本位于 `jmeter/` 目录。