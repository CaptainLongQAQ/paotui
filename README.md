# 校园跑腿后台管理系统

本仓库当前后台前端已统一为：`vue3-admin-better-main`

## 项目目录

- 后端服务：`admin-server/`
- 前端管理端：`vue3-admin-better-main/`
- 文档：`docs/`
- 数据库脚本：`sql/`

## 当前状态

### 后端 `admin-server`

- 技术栈：`Spring Boot 3.2.5 + MyBatis + MySQL 8`
- 默认数据库：`yule_campus_errand`
- 已完成：登录鉴权、工作台、用户、跑腿员、订单、售后、财务、配置、优惠券、系统管理

### 前端 `vue3-admin-better-main`

- 已基于 `vue3-admin-better-main` 重构为校园跑腿后台
- 已清理旧演示路由、无关页面、无关 API
- 保留参考项目原首页布局，并改造成校园跑腿后台首页
- 登录页已改为校园跑腿后台风格

## 默认账号

- 超级管理员：`admin / admin123456`
- 运营管理员：`operator / operator123`
- 财务管理员：`finance / finance123`

## 启动后端

```bash
cd admin-server
mvn spring-boot:run
```

默认地址：`http://127.0.0.1:8080`

### 数据库默认配置

- URL：`jdbc:mysql://127.0.0.1:3306/yule_campus_errand`
- 用户名：`root`
- 密码：`123456`

## 启动前端

```bash
cd vue3-admin-better-main
npm install
npm run serve:rspack
```

默认访问地址：`http://localhost:8091/#/login`

## 前端生产构建

```bash
cd vue3-admin-better-main
npm run build
```

## 说明

- 旧前端 `admin-web` 已移除，避免双前端并存
- 后台前端统一使用 `vue3-admin-better-main`
- 当前构建已验证通过
