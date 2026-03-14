const { getPointOverview, getSignInRecords, getSignInStatus, signIn } = require('../../services/points.js')
const { showError } = require('../../utils/helpers.js')

Page({
  data: {
    loading: false,
    signing: false,
    overview: {
      availablePoints: 0,
    },
    status: {
      signedToday: false,
      canSignIn: true,
      continuousDays: 0,
      totalSignedDays: 0,
      todayRewardPoints: 0,
      lastSignDate: '',
    },
    records: [],
  },

  onShow() {
    this.fetchData()
  },

  async fetchData() {
    this.setData({ loading: true })
    try {
      const [overviewRes, statusRes, recordsRes] = await Promise.all([
        getPointOverview(),
        getSignInStatus(),
        getSignInRecords(14),
      ])
      this.setData({
        overview: overviewRes.data || this.data.overview,
        status: statusRes.data || this.data.status,
        records: Array.isArray(recordsRes.data) ? recordsRes.data : [],
      })
    } catch (error) {
      showError((error && error.message) || '加载签到数据失败')
    } finally {
      this.setData({ loading: false })
    }
  },

  async handleSignIn() {
    if (this.data.signing || this.data.status.signedToday) {
      return
    }
    this.setData({ signing: true })
    try {
      const response = await signIn()
      const result = response.data || {}
      const reward = Number(result.rewardPoints || result.todayRewardPoints || 0)
      wx.showToast({
        title: reward > 0 ? `签到成功 +${reward}积分` : '签到成功',
        icon: 'success',
      })
      await this.fetchData()
    } catch (error) {
      showError((error && error.message) || '签到失败，请稍后重试')
    } finally {
      this.setData({ signing: false })
    }
  },
})
