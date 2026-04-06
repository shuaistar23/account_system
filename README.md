# 交易账务后端系统

基于 Spring Boot 3 + MyBatis-Plus + Redis + MySQL 的账务核心系统，实现了用户转账、充值、开户、日终对账等功能，并采用双重防重、乐观锁、事务等机制保证资金安全。

## 技术栈

- Java 17
- Spring Boot 3.5.13
- MyBatis-Plus 3.5.5
- MySQL 8.0
- Redis (借助Memurai安装)
- Maven
- JUnit 5 + Mockito（单元测试）
- Postman + Newman（接口自动化）

## 核心功能

| 功能   | 接口                               | 说明           |
|------|----------------------------------|--------------|
| 开户   | POST `/api/account/open`         | 创建账户，初始余额0   |
| 充值   | POST `/api/account/recharge`     | 向账户充值（支持幂等性） |
| 转账   | POST `/api/account/transfer`     | 账户间转账（双重防重）  |
| 查流水  | GET `/api/account/transactions`  | 分页查询交易记录     |
| 日终对账 | POST `/api/reconciliation/daily` | 统计每日收支报表     |

## 核心设计亮点

### 1. 双重防重
- **Redis 分布式锁**：基于 `tradeNo` 加锁，30秒自动过期，快速拦截重复请求。
- **数据库唯一索引**：`trade_record.uk_trade_no` 作为最终防线，保证数据不重复。

### 2. 乐观锁扣款
- 使用 `version` 字段，更新时 `WHERE balance >= amount AND version = oldVersion`，防止并发超卖。

### 3. 事务保证原子性
- `@Transactional(rollbackFor = Exception.class)` 保证转账/充值要么全成功，要么全回滚。

### 4. 全局异常处理
- 统一返回 `CommonResponse` 格式，业务异常返回400，系统异常返回500。

### 5. 日终对账
- 按日期统计每个账户的入账/出账总额，生成报表，用于财务核对。

## 快速运行

### 环境要求
- JDK 17
- MySQL 8.0（创建数据库 `trade_system`，执行 `docs/schema.sql`）
- Redis（默认端口6379）

### 配置修改
编辑 `application.yml`，修改数据库密码。

### 启动项目
```bash
mvn spring-boot:run