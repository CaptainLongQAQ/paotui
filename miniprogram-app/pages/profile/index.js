const { getProfile, getCoupons } = require('../../services/user.js')
const { getOrderList } = require('../../services/order.js')
const { getRunnerStatus } = require('../../services/runner.js')
const { logout, ensureSession } = require('../../services/auth.js')
const { go } = require('../../utils/helpers.js')
const { getToken } = require('../../utils/store.js')

const TAB_PAGES = new Set([
  '/pages/home/index',
  '/pages/order/list/index',
  '/pages/runner/entry/index',
  '/pages/profile/index'
])

function mapRunnerStatus(status) {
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
    profile: null,
    summary: { orderCount: 0, couponCount: 0, pointCount: 0 },
    runnerStatus: 'NOT_APPLIED',
    runnerStatusText: '未申请',
    avatarText: '微',
    loading: false,
    loadError: ''
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    if (!getToken()) {
      this.setData({
        profile: null,
        summary: { orderCount: 0, couponCount: 0, pointCount: 0 },
        runnerStatus: 'NOT_APPLIED',
        runnerStatusText: '未申请',
        avatarText: '微',
        loadError: ''
      })
      return
    }
    this.setData({ loading: true, loadError: '' })
    try {
      const session = await ensureSession()
      if (!session || !session.user) {
        this.setData({ profile: null, runnerStatus: 'NOT_APPLIED' })
        return
      }
      if (!session.user.selectionCompleted) {
        wx.reLaunch({ url: '/pages/school/select/index' })
        return
      }

      const result = await Promise.all([
        getProfile().catch(() => ({ data: {} })),
        getRunnerStatus().catch(() => ({ data: { status: 'NOT_APPLIED' } })),
        getOrderList().catch(() => ({ data: [] })),
        getCoupons().catch(() => ({ data: [] }))
      ])

      const profile = (result[0] && result[0].data) || {}
      const runnerStatus = ((result[1] && result[1].data) || {}).status || 'NOT_APPLIED'
      const orderList = Array.isArray(result[2] && result[2].data) ? result[2].data : []
      const couponList = Array.isArray(result[3] && result[3].data) ? result[3].data : []
      this.setData({
        profile,
        summary: {
          orderCount: orderList.length || Number(profile.orderCount || profile.totalOrders || 0),
          couponCount: couponList.length || Number(profile.couponCount || profile.coupons || 0),
          pointCount: Number(profile.pointBalance || 0),
        },
        runnerStatus,
        runnerStatusText: mapRunnerStatus(runnerStatus),
        avatarText: (profile.nickname || '微信用户').substring(0, 1),
        loadError: ''
      })
    } catch (error) {
      this.setData({ profile: null, loadError: (error && error.message) || '加载个人信息失败' })
    } finally {
      this.setData({ loading: false })
    }
  },
  handleGo(e) {
    const url = e.currentTarget.dataset.url
    if (!url) return
    if (TAB_PAGES.has(url)) {
      wx.switchTab({ url })
      return
    }
    go(url)
  },
  handleLogin() {
    wx.reLaunch({ url: '/pages/login/index' })
  },
  async handleLogout() {
    await logout()
    this.setData({
      profile: null,
      summary: { orderCount: 0, couponCount: 0, pointCount: 0 },
      runnerStatus: 'NOT_APPLIED',
      runnerStatusText: '未申请',
      avatarText: '微'
    })
    wx.showToast({ title: '已退出登录', icon: 'success' })
    wx.reLaunch({ url: '/pages/login/index' })
  }
})
