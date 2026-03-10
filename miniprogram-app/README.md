# 小程序前端说明

## 目录

- 小程序项目：`miniprogram-app/`
- 需求文档：`docs/校园跑腿项目需求文档.md`
- 接口清单：`docs/接口清单.md`

## 当前实现

- 已完成学生端主流程：首页、下单、支付、订单、地址、消息、优惠券、个人中心
- 已完成跑腿员端主流程：申请、抢单大厅、我的订单、订单详情、收益中心
- 已切换到真实后端接口，默认请求 `http://127.0.0.1:8080/api/app`
- 页面主题已调整为简约绿色系，去除蓝紫色渐变风格

## 使用方式

1. 启动后端服务：`admin-server`
2. 打开微信开发者工具并导入目录 `miniprogram-app`
3. 在 `miniprogram-app` 目录执行 `npm install`，或使用当前已安装的依赖
4. 在微信开发者工具中执行“工具 -> 构建 npm”，生成小程序可用的 `@vant/weapp` 组件依赖
5. 使用你自己的测试 `appid` 或开发者工具提供的测试号
6. 确认 `miniprogram-app/config/index.js` 中 `useMock` 为 `false`
7. 如后端地址不同，请同步修改 `baseUrl`

## 关键文件

- 全局配置：`miniprogram-app/config/index.js`
- 请求封装：`miniprogram-app/utils/request.js`
- 学生端服务：`miniprogram-app/services/order.js`
- 跑腿员端服务：`miniprogram-app/services/runner.js`
- 全局主题：`miniprogram-app/app.wxss`

## 联调建议

- 先验证登录、首页、下单、支付、订单列表
- 再验证跑腿员申请、抢单、履约、收益明细
- 最后在微信开发者工具中检查页面层级、触控区域和空状态展示
