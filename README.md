# 数字化餐饮管理系统（Campus Dining Platform）

基于 **Spring Boot 2.7 + MyBatis + MySQL + Redis** 构建的多模块餐饮点餐与商家运营管理后端系统，覆盖管理端菜品/套餐/订单运营与移动端用户下单全流程。

## 模块结构

```text
campus-dining-platform
├── sky-common   # 通用常量、异常定义、JWT 工具、阿里云 OSS 与统一返回结果封装
├── sky-pojo     # Entity / DTO / VO 数据模型定义
└── sky-server   # Controller / Service / Mapper / 拦截器 / 定时任务与 WebSocket 通知
```

## 核心技术特性

- **分层与多模块拆分**：按照通用层（`common`）、模型层（`pojo`）、服务层（`server`）解耦管理端与用户端接口。
- **鉴权与拦截**：基于 JWT 实现管理端与用户端双令牌校验，结合自定义拦截器与 `ThreadLocal` 维护当前登录上下文。
- **公共字段自动填充**：通过自定义注解 + Spring AOP 切面统一注入 `createTime`、`updateTime`、`createUser`、`updateUser`。
- **缓存与高并发读优化**：使用 Redis + Spring Cache 缓存分类菜品数据与门店营业状态，变更时清理对应缓存保证一致性。
- **订单状态流转与实时通知**：支持购物车管理、下单状态校验、定时任务处理超时未支付/派送中订单，并通过 WebSocket 向管理端推送新单与催单提醒。
- **文件存储与接口文档**：集成阿里云 OSS 图片上传与 Knife4j / Swagger 接口文档调试。

## 本地运行准备

> 敏感配置已全部改为环境变量占位符，请勿将真实密钥提交至版本库。

1. 准备 **JDK 11+**、**Maven 3.6+**、**MySQL 8.0** 与 **Redis**。
2. 通过环境变量（或本地未跟踪的 `application-local.yml`）配置：
   - `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD`
   - `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD`
   - `JWT_ADMIN_SECRET` / `JWT_USER_SECRET`
   - `ALI_OSS_*`、`WECHAT_APPID` / `WECHAT_SECRET`、`BAIDU_MAP_AK`（按需）
3. 编译与启动：

```bash
mvn clean compile
mvn -pl sky-server spring-boot:run
```
