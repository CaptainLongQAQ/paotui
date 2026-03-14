const { getMyLotteryRecords, getMyLotteryWins } = require('../../../services/lottery.js')
const { showError } = require('../../../utils/helpers.js')

Page({
  data: {
    activeTab: 'draw',
    drawRecords: [],
    winRecords: [],
    loading: false,
  },

  onShow() {
    this.fetchData()
  },

  async fetchData() {
    this.setData({ loading: true })
    try {
      const [drawRes, winRes] = await Promise.all([getMyLotteryRecords(), getMyLotteryWins()])
      this.setData({
        drawRecords: Array.isArray(drawRes.data) ? drawRes.data : [],
        winRecords: Array.isArray(winRes.data) ? winRes.data : [],
      })
    } catch (error) {
      showError((error && error.message) || '加载抽奖记录失败')
    } finally {
      this.setData({ loading: false })
    }
  },

  handleSwitchTab(e) {
    const tab = e.currentTarget.dataset.tab
    if (!tab || tab === this.data.activeTab) return
    this.setData({ activeTab: tab })
  },
})
