const {
  getPointOverview,
  getPointRecords,
  getSignInStatus,
  signIn,
} = require('../../services/points.js')
const { go, showError } = require('../../utils/helpers.js')

Page({
  data: {
    loading: false,
    signLoading: false,
    overview: {
      availablePoints: 0,
      totalEarnedPoints: 0,
      totalSpentPoints: 0,
      todayEarnedPoints: 0,
      todaySpentPoints: 0,
    },
    signStatus: {
      signedToday: false,
      canSignIn: true,
      continuousDays: 0,
      totalSignedDays: 0,
      todayRewardPoints: 0,
    },
    records: [],
  },

  onShow() {
    this.fetchData()
  },

  async fetchData() {
    this.setData({ loading: true })
    try {
      const [overviewRes, recordsRes, signStatusRes] = await Promise.all([
        getPointOverview(),
        getPointRecords({ pageNum: 1, pageSize: 30 }),
        getSignInStatus(),
      ])
      this.setData({
        overview: overviewRes.data || this.data.overview,
        records: Array.isArray(recordsRes.data) ? recordsRes.data : [],
        signStatus: signStatusRes.data || this.data.signStatus,
      })
    } catch (error) {
      showError((error && error.message) || '加载积分数据失败')
    } finally {
      this.setData({ loading: false })
    }
  },

  async handleSignIn() {
    if (this.data.signLoading || this.data.signStatus.signedToday) {
      return
    }
    this.setData({ signLoading: true })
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
      this.setData({ signLoading: false })
    }
  },

  handleGoSignIn() {
    go('/pages/signin/index')
  },
})
