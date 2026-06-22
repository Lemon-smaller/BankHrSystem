# 银行员工绩效与考勤管理分析系统

本项目包含 Spring Boot 后端、Vue 管理后台、微信小程序员工端、MySQL 初始化脚本和 Docker Compose 部署配置。

## 目录

- `backend`：Spring Boot 2.7.18 后端，JDK 8 兼容
- `admin-web`：Vue 3 + Element Plus + ECharts 管理后台
- `wx-miniprogram`：微信小程序员工端
- `sql/init.sql`：MySQL 表结构与演示数据
- `nginx/nginx.conf`：统一入口反向代理
- `docker-compose.yml`：MySQL、Redis、Kafka、Zookeeper、后端、前端、Nginx 编排

## 默认账号

- 管理后台：`admin / admin123`
- 小程序演示员工号：`E0001` 到 `E0008`

## 本地启动

后端：

```bash
cd backend
mvn clean package
mvn spring-boot:run
```

管理后台：

```bash
cd admin-web
npm install
npm run dev
```

微信小程序：

用微信开发者工具打开 `wx-miniprogram`。如果未启用 Nginx，把 `wx-miniprogram/app.js` 里的 `baseUrl` 改为 `http://localhost:8080`。

如果小程序报 `POST http://localhost/wx-api/login net::ERR_CONNECTION_REFUSED`，说明 80 端口的 Nginx 统一入口没有启动。请先执行 `docker compose up -d --build library-nginx`，或把 `wx-miniprogram/app.js` 的 `baseUrl` 临时改为 `http://localhost:8080` 直连后端。

## Docker 部署

先打包后端，再启动容器：

```bash
cd backend
mvn clean package
cd ..
docker compose up -d --build
```

访问：

- 统一入口：`http://localhost`
- 管理后台容器直连：`http://localhost:3000`
- 后端 API：`http://localhost:8080`
- MySQL：`localhost:3307`

注意：`sql/init.sql` 只会在 MySQL 数据目录首次创建时自动执行。如果已经存在 `mysql-data`，需要清空该目录或手动导入脚本。

## 已实现功能

- 管理员登录、JWT 鉴权、跨域与统一返回体
- 员工档案 CRUD
- 员工签到、签退、考勤记录、工时统计
- 请假申请与后台审批
- 绩效记录维护、KPI 趋势、分布统计
- 培训记录维护、培训类型统计
- 预警列表与处理
- 看板总览、部门分布、考勤图表、绩效图表、协作图谱

## 接口前缀

- 管理后台：`/admin-api`
- 微信小程序：`/wx-api`
