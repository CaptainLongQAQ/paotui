const { getRunnerOrderDetail, updateRunnerOrder } = require('../../../services/runner.js')
const { withOrderDisplay, withLogDisplay } = require('../../../utils/view.js')
const { showSuccess } = require('../../../utils/helpers.js')

function formatTimeline(logs = []) {
  return logs
    .map(withLogDisplay)
    .slice()
    .reverse()
    .map((item, index, array) => ({
      ...item,
      isLatest: index === 0,
      isLast: index === array.length - 1
    }))
}

Page({
  data: { id: '', detail: null },
  onLoad(options) {
    this.setData({ id: options.id })
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    const res = await getRunnerOrderDetail(this.data.id)
    const detail = withOrderDisplay(res.data || {})
    detail.logs = formatTimeline(detail.logs || [])
    this.setData({ detail })
  },
  async handleAction(e) {
    const action = e.currentTarget.dataset.action
    await updateRunnerOrder(this.data.id, action)
    showSuccess('订单状态已更新')
    this.fetchData()
  },
})
