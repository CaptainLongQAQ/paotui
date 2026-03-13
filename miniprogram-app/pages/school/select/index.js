const { getSchools, getCampusesBySchool } = require('../../../services/home.js')
const { selectCampus } = require('../../../services/user.js')
const { getProfile, setProfile } = require('../../../utils/store.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    loading: false,
    submitting: false,
    schools: [],
    campuses: [],
    schoolIndex: 0,
    campusIndex: 0,
    schoolId: null,
    campusId: null,
    errorMessage: ''
  },

  onShow() {
    this.bootstrap()
  },

  async bootstrap() {
    this.setData({ loading: true, errorMessage: '' })
    try {
      const profile = getProfile() || {}
      const schoolRes = await getSchools()
      const schools = Array.isArray(schoolRes.data) ? schoolRes.data : []
      if (!schools.length) {
        this.setData({ schools: [], campuses: [], schoolId: null, campusId: null, errorMessage: '暂无可用学校，请联系管理员配置' })
        return
      }
      let schoolId = profile.schoolId
      let schoolIndex = schools.findIndex((item) => Number(item.id) === Number(schoolId))
      if (schoolIndex < 0) {
        schoolIndex = 0
        schoolId = schools[0].id
      }

      const campusRes = await getCampusesBySchool(schoolId)
      const campuses = Array.isArray(campusRes.data) ? campusRes.data : []
      if (!campuses.length) {
        this.setData({
          schools,
          campuses: [],
          schoolId,
          campusId: null,
          schoolIndex,
          campusIndex: 0,
          errorMessage: '该学校暂无可用校区，请联系管理员配置'
        })
        return
      }
      let campusId = profile.campusId
      let campusIndex = campuses.findIndex((item) => Number(item.id) === Number(campusId))
      if (campusIndex < 0) {
        campusIndex = 0
        campusId = campuses[0].id
      }

      this.setData({
        schools,
        campuses,
        schoolIndex,
        campusIndex,
        schoolId,
        campusId
      })
    } catch (error) {
      this.setData({ errorMessage: (error && error.message) || '加载学校信息失败' })
    } finally {
      this.setData({ loading: false })
    }
  },

  async handleSchoolChange(event) {
    const nextIndex = Number(event.detail.value || 0)
    const targetSchool = this.data.schools[nextIndex]
    if (!targetSchool) return
    this.setData({ loading: true, schoolIndex: nextIndex, schoolId: targetSchool.id, campusIndex: 0, campusId: null, campuses: [], errorMessage: '' })
    try {
      const campusRes = await getCampusesBySchool(targetSchool.id)
      const campuses = Array.isArray(campusRes.data) ? campusRes.data : []
      if (!campuses.length) {
        this.setData({ campuses: [], campusId: null, errorMessage: '该学校暂无可用校区，请联系管理员配置' })
        return
      }
      this.setData({ campuses, campusIndex: 0, campusId: campuses[0].id })
    } catch (error) {
      this.setData({ errorMessage: (error && error.message) || '加载校区失败' })
    } finally {
      this.setData({ loading: false })
    }
  },

  handleCampusChange(event) {
    const nextIndex = Number(event.detail.value || 0)
    const campus = this.data.campuses[nextIndex]
    if (!campus) return
    this.setData({ campusIndex: nextIndex, campusId: campus.id, errorMessage: '' })
  },

  async handleConfirm() {
    if (this.data.submitting) return
    if (!this.data.schoolId || !this.data.campusId) {
      showError('请先选择学校和校区')
      return
    }
    this.setData({ submitting: true, errorMessage: '' })
    try {
      const response = await selectCampus({
        schoolId: this.data.schoolId,
        campusId: this.data.campusId
      })
      const profile = response.data || {}
      setProfile(profile)
      const app = getApp()
      app.globalData.user = profile
      app.globalData.currentSchoolId = profile.schoolId || this.data.schoolId
      app.globalData.currentCampusId = profile.campusId || this.data.campusId
      showSuccess('已完成校区设置')
      wx.switchTab({ url: '/pages/home/index' })
    } catch (error) {
      const message = (error && error.message) || '设置失败，请稍后重试'
      this.setData({ errorMessage: message })
      showError(message)
    } finally {
      this.setData({ submitting: false })
    }
  }
})
