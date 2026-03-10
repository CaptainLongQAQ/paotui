const { getOrderHall, acceptOrder } = require('../../../services/runner.js')
const { withOrderDisplay } = require('../../../utils/view.js')
const { showSuccess, showError, go } = require('../../../utils/helpers.js')

Page({
  data: {
    list: [],
    loading: false
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    this.setData({ loading: true })
    try {
      const res = await getOrderHall()
      this.setData({ list: (res.data || []).map(withOrderDisplay) })
    } catch (error) {
      this.setData({ list: [] })
      showError((error && error.message) || '加载抢单大厅失败')
    } finally {
      this.setData({ loading: false })
    }
  },
  async handleAccept(e) {
    await acceptOrder(e.currentTarget.dataset.id)
    showSuccess('接单成功')
    this.fetchData()
  },
  handleDetail(e) {
    go('/pages/runner/order-detail/index?id=' + e.currentTarget.dataset.id)
  }
})
