const { getOrderList, cancelOrder, confirmOrder } = require('../../../services/order.js')
const { withOrderDisplay } = require('../../../utils/view.js')
const { showSuccess, showError, go } = require('../../../utils/helpers.js')

const STATUS_TABS = [
  { key: 'ALL', label: '全部' },
  { key: 'WAIT_PAY', label: '待支付' },
  { key: 'WAIT_ACCEPT', label: '待接单' },
  { key: 'IN_PROGRESS', label: '进行中' },
  { key: 'FINISHED', label: '已完成' },
  { key: 'AFTER_SALE', label: '售后中' }
]

const SERVICE_TABS = [
  { key: 'ALL', label: '全部类型' },
  { key: 'express', label: '快递代取' },
  { key: 'takeout', label: '外卖代取' },
  { key: 'buy', label: '校内代买' },
  { key: 'delivery', label: '物品代送' },
  { key: 'custom', label: '其他订单' }
]

function normalizeType(type) {
  const key = String(type || '').toLowerCase()
  if (['express', 'takeout', 'buy', 'delivery', 'custom'].includes(key)) return key
  return 'custom'
}

Page({
  data: {
    tabs: STATUS_TABS,
    serviceTabs: SERVICE_TABS,
    currentTab: 'ALL',
    currentType: 'ALL',
    rawList: [],
    list: [],
    loading: false
  },
  onShow() {
    const app = getApp()
    const preset = app.globalData.orderListPreset || {}
    this.setData({ currentTab: preset.status || 'ALL', currentType: preset.type || 'ALL' })
    app.globalData.orderListPreset = null
    this.fetchData()
  },
  async fetchData() {
    this.setData({ loading: true })
    try {
      const params = this.data.currentTab === 'ALL' ? {} : { status: this.data.currentTab }
      const res = await getOrderList(params)
      const rawList = (res.data || []).map(withOrderDisplay)
      this.setData({ rawList }, () => this.applyFilters())
    } catch (error) {
      this.setData({ rawList: [], list: [] })
      showError((error && error.message) || '加载订单列表失败')
    } finally {
      this.setData({ loading: false })
    }
  },
  applyFilters() {
    const rawList = this.data.rawList || []
    const currentType = this.data.currentType
    const list = currentType === 'ALL' ? rawList : rawList.filter((item) => normalizeType(item.serviceType) === currentType)
    this.setData({ list })
  },
  handleTabChange(e) {
    const currentTab = e.currentTarget.dataset.tab || 'ALL'
    this.setData({ currentTab }, () => this.fetchData())
  },
  handleTypeChange(e) {
    const currentType = e.currentTarget.dataset.type || 'ALL'
    this.setData({ currentType }, () => this.applyFilters())
  },
  handleOpenDetail(e) {
    go('/pages/order/detail/index?id=' + e.currentTarget.dataset.id)
  },
  handlePay(e) {
    go('/pages/order/pay/index?id=' + e.currentTarget.dataset.id)
  },
  async handleCancel(e) {
    await cancelOrder(e.currentTarget.dataset.id)
    showSuccess('订单已取消')
    this.fetchData()
  },
  async handleConfirm(e) {
    await confirmOrder(e.currentTarget.dataset.id)
    showSuccess('订单已确认完成')
    this.fetchData()
  },
  handleComment(e) {
    go('/pages/comment/form/index?orderId=' + e.currentTarget.dataset.id)
  },
  handleComplaint(e) {
    go('/pages/complaint/form/index?orderId=' + e.currentTarget.dataset.id)
  }
})
