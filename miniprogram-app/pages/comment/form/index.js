const { submitComment } = require('../../../services/order.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    orderId: '',
    scores: [1, 2, 3, 4, 5],
    form: { score: 5, content: '' }
  },
  onLoad(options) {
    this.setData({ orderId: options.orderId || '' })
  },
  handleScore(e) {
    this.setData({ 'form.score': Number(e.currentTarget.dataset.score) })
  },
  handleInput(e) {
    this.setData({ 'form.content': e.detail.value })
  },
  async handleSubmit() {
    if (!this.data.form.content) {
      showError('请填写评价内容')
      return
    }
    await submitComment({ orderId: this.data.orderId, ...this.data.form })
    showSuccess('评价提交成功')
    wx.navigateBack()
  }
})
