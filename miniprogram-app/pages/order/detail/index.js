const { getOrderDetail, getOrderLogs, cancelOrder, confirmOrder } = require('../../../services/order.js')
const { withOrderDisplay, withLogDisplay } = require('../../../utils/view.js')
const { showSuccess, showError, go } = require('../../../utils/helpers.js')

function formatTimeline(logs = []) {
  const list = logs
    .map(withLogDisplay)
    .slice()
    .reverse()
    .map((item, index, array) => ({
      ...item,
      isLatest: index === 0,
      isLast: index === array.length - 1
    }))
  return list
}

Page({
  data: {
    id: '',
    detail: null,
    logs: []
  },
  onLoad(options) {
    this.setData({ id: options.id })
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    try {
      const result = await Promise.all([getOrderDetail(this.data.id), getOrderLogs(this.data.id)])
      this.setData({
        detail: withOrderDisplay((result[0] && result[0].data) || {}),
        logs: formatTimeline((result[1] && result[1].data) || [])
      })
    } catch (error) {
      showError((error && error.message) || '加载订单详情失败')
    }
  },
  handlePay() {
    go('/pages/order/pay/index?id=' + this.data.id)
  },
  async handleCancel() {
    await cancelOrder(this.data.id)
    showSuccess('订单已取消')
    this.fetchData()
  },
  async handleConfirm() {
    await confirmOrder(this.data.id)
    showSuccess('订单已确认完成')
    this.fetchData()
  },
  handleComment() {
    go('/pages/comment/form/index?orderId=' + this.data.id)
  },
  handleComplaint() {
    go('/pages/complaint/form/index?orderId=' + this.data.id)
  }
})
