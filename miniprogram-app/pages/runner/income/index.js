const { getRunnerIncomeOverview, getRunnerIncomeList, applyRunnerWithdraw } = require('../../../services/runner.js')
const { formatPrice } = require('../../../utils/format.js')
const { withIncomeDisplay } = require('../../../utils/view.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    overview: {
      totalIncome: 0,
      withdrawable: 0,
      frozenAmount: 0,
      withdrawnAmount: 0,
      pendingWithdrawAmount: 0,
      minWithdrawAmount: 10,
      orderCount: 0,
      totalIncomeText: '0.00',
      withdrawableText: '0.00',
      frozenAmountText: '0.00',
      withdrawnAmountText: '0.00',
      pendingWithdrawAmountText: '0.00',
      minWithdrawAmountText: '10.00',
      todayIncomeText: '0.00'
    },
    list: [],
    withdrawAmount: '',
    canWithdraw: false,
    hasPendingWithdraw: false,
    submitting: false
  },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    try {
      const result = await Promise.all([getRunnerIncomeOverview(), getRunnerIncomeList()])
      const overview = (result[0] && result[0].data) || {}
      const list = (result[1] && result[1].data) || []
      const withdrawnAmount = overview.withdrawnAmount != null
        ? Number(overview.withdrawnAmount || 0)
        : Number(overview.totalIncome || 0) - Number(overview.withdrawable || 0)
      const frozenAmount = Number(overview.frozenAmount || 0)
      const withdrawable = Number(overview.withdrawable || 0)
      const pendingWithdrawAmount = Number(overview.pendingWithdrawAmount || 0)
      const minWithdrawAmount = Number(overview.minWithdrawAmount || 10)

      this.setData({
        overview: {
          ...overview,
          withdrawnAmount,
          frozenAmount,
          withdrawable,
          pendingWithdrawAmount,
          minWithdrawAmount,
          totalIncomeText: formatPrice(overview.totalIncome),
          withdrawableText: formatPrice(withdrawable),
          frozenAmountText: formatPrice(frozenAmount),
          withdrawnAmountText: formatPrice(withdrawnAmount),
          pendingWithdrawAmountText: formatPrice(pendingWithdrawAmount),
          minWithdrawAmountText: formatPrice(minWithdrawAmount),
          todayIncomeText: formatPrice(overview.todayIncome)
        },
        list: list.map(withIncomeDisplay),
        canWithdraw: withdrawable > 0,
        hasPendingWithdraw: pendingWithdrawAmount > 0
      })
    } catch (error) {
      showError((error && error.message) || '加载收益数据失败')
      this.setData({ list: [], canWithdraw: false, hasPendingWithdraw: false })
    }
  },
  handleWithdrawInput(e) {
    const value = e && e.detail && typeof e.detail === 'object' && Object.prototype.hasOwnProperty.call(e.detail, 'value')
      ? e.detail.value
      : e.detail
    this.setData({ withdrawAmount: value })
  },
  handleWithdrawAll() {
    if (!this.data.canWithdraw) return
    this.setData({ withdrawAmount: this.data.overview.withdrawableText })
  },
  async handleWithdraw() {
    if (this.data.submitting) return
    const amount = Number(this.data.withdrawAmount || 0)
    const withdrawable = Number(this.data.overview.withdrawable || 0)
    const minWithdrawAmount = Number(this.data.overview.minWithdrawAmount || 10)
    if (!amount || amount <= 0) {
      showError('请输入有效的提现金额')
      return
    }
    if (amount < minWithdrawAmount) {
      showError('最低提现金额为 ¥' + this.data.overview.minWithdrawAmountText)
      return
    }
    if (amount > withdrawable) {
      showError('提现金额不能超过可提现余额')
      return
    }
    this.setData({ submitting: true })
    try {
      await applyRunnerWithdraw({ amount })
      showSuccess('提现申请已提交')
      this.setData({ withdrawAmount: '' })
      await this.fetchData()
    } catch (error) {
      showError((error && error.message) || '提交提现申请失败')
    } finally {
      this.setData({ submitting: false })
    }
  },
  formatPrice
})
