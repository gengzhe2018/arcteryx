# 商品监控与购买控制台

前后端分离项目骨架：

- `frontend/`：前端代码Vue 3 + Vite
- `backend/`： 后端代码  Spring Boot 3 + Java 21 + Maven
- 数据库：MySQL 8
- ORM：MyBatis-Plus
- 缓存：Redis

## 启动 MySQL 和 Redis

```powershell
docker compose up -d
```

## 启动后端

```powershell
cd backend
mvn spring-boot:run
```

默认连接 `localhost:3306/arcteryx`（用户名 `root`，密码 `123456768`）和 `localhost:6379`。建表脚本在 `backend/src/main/resources/schema.sql`。


## 启动前端

```powershell
cd frontend
npm install
npm run dev
```

前端地址：<http://localhost:5173>



当前版本提供 IP 资源录入、Redis 使用计数、每 5 分钟同步计数到 MySQL 和购买结果记录等基础能力；真实官网监控与下单接入应按目标站点规则单独设计。
