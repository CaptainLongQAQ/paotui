export function getNoticeList() {
  return Promise.resolve({
    code: 0,
    data: [
      {
        title: '欢迎使用校园跑腿后台管理系统',
        time: '2026-03-08',
        content: '当前首页公告已切换为本地静态数据，避免外部接口超时影响页面加载。',
      },
      {
        title: '接口联调说明',
        time: '2026-03-08',
        content: '登录、用户信息等核心接口已改为通过 /api 代理转发到后端服务。',
      },
    ],
  })
}
