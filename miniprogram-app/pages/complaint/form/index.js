const { submitComplaint } = require('../../../services/order.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    orderId: '',
    reason: ''
  },
  onLoad(options) {
    this.setData({ orderId: options.orderId || '' })
  },
  handleInput(e) {
    this.setData({ reason: e.detail.value })
  },
  async handleSubmit() {
    if (!this.data.reason) {
      showError('请填写投诉原因')
      return
    }
    await submitComplaint({ orderId: this.data.orderId, reason: this.data.reason })
    showSuccess('投诉已提交，平台会尽快处理')
    wx.navigateBack()
  }
})
