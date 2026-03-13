const { getHomeData, getCampusesBySchool } = require('../../services/home.js')
const { selectCampus } = require('../../services/user.js')
const { setProfile } = require('../../utils/store.js')
const { go, showError, showSuccess } = require('../../utils/helpers.js')

Page({
  data: {
    loading: false,
    switchingCampus: false,
    homeData: {
      banners: [],
      notices: [],
      serviceTypes: [],
      stats: {}
    },
    campuses: [],
    currentCampusName: '请选择校区',
    currentSchoolName: '请选择学校',
    currentSchoolId: null,
    currentCampusId: null
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    this.setData({ loading: true })
    try {
      const homeRes = await getHomeData()
      const homeData = homeRes.data || {}
      if (!homeData.selectionCompleted) {
        wx.reLaunch({ url: '/pages/school/select/index' })
        return
      }
      const school = homeData.school || {}
      const campus = homeData.campus || {}
      const campusRes = await getCampusesBySchool(school.id)
      const campuses = campusRes.data || []
      this.setData({
        homeData: {
          banners: homeData.banners || [],
          notices: homeData.notices || [],
          serviceTypes: homeData.serviceTypes || [],
          stats: homeData.stats || {}
        },
        campuses,
        currentCampusName: campus.name || '请选择校区',
        currentSchoolName: school.name || '请选择学校',
        currentSchoolId: school.id || null,
        currentCampusId: campus.id || null
      })
    } catch (error) {
      showError((error && error.message) || '加载首页数据失败')
    } finally {
      this.setData({ loading: false })
    }
  },
  handleChooseCampus() {
    const itemList = (this.data.campuses || []).map((item) => item.name)
    if (!itemList.length || this.data.switchingCampus) return
    wx.showActionSheet({
      itemList,
      success: async ({ tapIndex }) => {
        const target = this.data.campuses[tapIndex]
        if (!target || Number(target.id) === Number(this.data.currentCampusId)) return
        this.setData({ switchingCampus: true })
        try {
          const response = await selectCampus({
            schoolId: this.data.currentSchoolId,
            campusId: target.id
          })
          const profile = response.data || {}
          setProfile(profile)
          const app = getApp()
          app.globalData.user = profile
          app.globalData.currentSchoolId = profile.schoolId
          app.globalData.currentCampusId = profile.campusId
          this.setData({
            currentCampusId: target.id,
            currentCampusName: target.name
          })
          showSuccess('校区已切换')
          this.fetchData()
        } catch (error) {
          showError((error && error.message) || '切换校区失败')
        } finally {
          this.setData({ switchingCampus: false })
        }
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
