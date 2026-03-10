export function getList() {
  return Promise.resolve({
    code: 0,
    data: [
      {
        title: '校园跑腿后台已接入本地数据',
        url: '#',
      },
      {
        title: '如需公告轮播，可对接 /api/admin/notices',
        url: '#',
      },
    ],
  })
}
