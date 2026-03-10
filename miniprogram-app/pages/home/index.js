const { getHomeData, getCampuses } = require('../../services/home.js')
const { go, showError } = require('../../utils/helpers.js')

Page({
  data: {
    loading: false,
    homeData: {
      banners: [],
      notices: [],
      serviceTypes: [],
      stats: {}
    },
    campuses: [],
    currentCampusName: '主校区'
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    this.setData({ loading: true })
    try {
      const result = await Promise.all([getHomeData(), getCampuses()])
      const homeRes = result[0] || { data: {} }
      const campusRes = result[1] || { data: [] }
      const homeData = homeRes.data || {}
      this.setData({
        homeData: {
          banners: homeData.banners || [],
          notices: homeData.notices || [],
          serviceTypes: homeData.serviceTypes || [],
          stats: homeData.stats || {}
        },
        campuses: campusRes.data || [],
        currentCampusName: (homeData.campus || {}).name || '主校区'
      })
    } catch (error) {
      showError((error && error.message) || '加载首页数据失败')
    } finally {
      this.setData({ loading: false })
    }
  },
  handleChooseCampus() {
    const itemList = (this.data.campuses || []).map((item) => item.name)
    if (!itemList.length) return
    wx.showActionSheet({
      itemList,
      success: ({ tapIndex }) => {
        const target = this.data.campuses[tapIndex]
        this.setData({ currentCampusName: target ? target.name : this.data.currentCampusName })
      }
    })
  },
  handleOpenService(e) {
    const type = e.currentTarget.dataset.type
    go('/pages/order/create/index?type=' + type)
  },
  handleOpenNotice() {
    go('/pages/message/index')
  },
  handleGoOrders() {
    const app = getApp()
    app.globalData.orderListPreset = { status: 'ALL', type: 'ALL' }
    wx.switchTab({ url: '/pages/order/list/index' })
  },
  handleGoCoupons() {
    go('/pages/coupon/index')
  },
  handleGoAddresses() {
    go('/pages/address/list/index')
  }
})
