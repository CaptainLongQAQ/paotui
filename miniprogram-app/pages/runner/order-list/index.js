const { getRunnerOrders } = require('../../../services/runner.js')
const { withOrderDisplay } = require('../../../utils/view.js')
const { go } = require('../../../utils/helpers.js')

Page({
  data: { list: [] },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    const res = await getRunnerOrders()
    this.setData({ list: (res.data || []).map(withOrderDisplay) })
  },
  handleDetail(e) {
    go(`/pages/runner/order-detail/index?id=${e.currentTarget.dataset.id}`)
  },
})
