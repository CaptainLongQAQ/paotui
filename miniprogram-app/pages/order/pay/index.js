const { getOrderDetail, payCreate, cancelUnpaid } = require('../../../services/order.js')
const { withOrderDisplay } = require('../../../utils/view.js')
const { showSuccess, go } = require('../../../utils/helpers.js')

Page({
  data: {
    id: '',
    detail: null,
    payChannel: 'wechat'
  },
  onLoad(options) {
    this.setData({ id: options.id })
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    const res = await getOrderDetail(this.data.id)
    this.setData({ detail: withOrderDisplay(res.data || {}) })
  },
  handleSelectChannel(e) {
    this.setData({ payChannel: e.currentTarget.dataset.channel })
  },
  async handlePay() {
    await payCreate({ orderId: this.data.id, payChannel: this.data.payChannel })
    showSuccess('支付成功')
    go(`/pages/order/detail/index?id=${this.data.id}`)
  },
  async handleCancel() {
    await cancelUnpaid(this.data.id)
    showSuccess('未支付订单已取消')
    go(`/pages/order/detail/index?id=${this.data.id}`)
  },
})
