const { getRunnerStatus, updateServiceStatus, getRunnerIncomeOverview } = require('../../../services/runner.js')
const { formatPrice } = require('../../../utils/format.js')
const { go, showError, showSuccess } = require('../../../utils/helpers.js')

function mapStatus(status) {
  const map = {
    NOT_APPLIED: '未申请',
    PENDING: '审核中',
    APPROVED: '已通过',
    REJECTED: '已拒绝'
  }
  return map[status] || status || '--'
}

Page({
  data: {
    status: 'NOT_APPLIED',
    serviceStatus: 'OFF',
    overview: {
      totalIncomeText: '0.00',
      withdrawableText: '0.00',
      todayIncomeText: '0.00',
      orderCount: 0
    },
    statusText: '未申请',
    loading: false
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    this.setData({ loading: true })
    try {
      const result = await Promise.all([getRunnerStatus(), getRunnerIncomeOverview()])
      const statusData = (result[0] && result[0].data) || {}
      const overview = (result[1] && result[1].data) || {}
      this.setData({
        status: statusData.status || 'NOT_APPLIED',
        serviceStatus: statusData.serviceStatus || 'OFF',
        overview: {
          ...overview,
          orderCount: Number(overview.orderCount || 0),
          totalIncomeText: formatPrice(overview.totalIncome),
          withdrawableText: formatPrice(overview.withdrawable),
          todayIncomeText: formatPrice(overview.todayIncome)
        },
        statusText: mapStatus(statusData.status)
      })
    } catch (error) {
      showError((error && error.message) || '加载跑腿员中心失败')
    } finally {
      this.setData({ loading: false })
    }
  },
  handleGo(e) {
    const url = e.currentTarget.dataset.url
    if (url) go(url)
  },
  async handleToggle(e) {
    const checked = e && e.detail && typeof e.detail === 'object' && Object.prototype.hasOwnProperty.call(e.detail, 'value')
      ? e.detail.value
      : e.detail
    const serviceStatus = checked ? 'ON' : 'OFF'
    await updateServiceStatus({ serviceStatus })
    this.setData({ serviceStatus })
    showSuccess(serviceStatus === 'ON' ? '已开启接单' : '已暂停接单')
  }
})
