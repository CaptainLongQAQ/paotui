const { getLotteryActivities, getLotteryActivityDetail, drawLottery } = require('../../services/lottery.js')
const { getPointOverview } = require('../../services/points.js')
const { go, showError } = require('../../utils/helpers.js')

const GRID_SIZE = 8

function buildRequestId() {
  return `DRAW_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`
}

function normalizePrizeText(prize = {}) {
  const type = String(prize.prizeType || '').toUpperCase()
  if (type === 'POINTS') {
    return `${Number(prize.prizeValue || 0)}积分`
  }
  if (type === 'COUPON') {
    return '优惠券'
  }
  return '谢谢参与'
}

function buildPrizeGrid(prizes = []) {
  const list = (Array.isArray(prizes) ? prizes : []).slice(0, GRID_SIZE).map((item) => ({
    id: item.id,
    prizeName: item.prizeName || '神秘奖品',
    prizeType: item.prizeType || 'NONE',
    prizeValue: item.prizeValue || 0,
    remainStock: Number(item.remainStock || 0),
    subTitle: normalizePrizeText(item),
    virtual: false,
  }))

  while (list.length < GRID_SIZE) {
    list.push({
      id: `virtual_${list.length + 1}`,
      prizeName: '谢谢参与',
      prizeType: 'NONE',
      prizeValue: 0,
      remainStock: 999999,
      subTitle: '祝你好运',
      virtual: true,
    })
  }
  return list
}

function findTargetIndex(drawResult, displayPrizes = []) {
  const prizeId = Number(drawResult && drawResult.prizeId)
  if (prizeId) {
    const exactIndex = displayPrizes.findIndex((item) => Number(item.id) === prizeId)
    if (exactIndex >= 0) return exactIndex
  }
  if (drawResult && drawResult.isWin) {
    const winIndex = displayPrizes.findIndex((item) => item.prizeType !== 'NONE')
    if (winIndex >= 0) return winIndex
  }
  const noneIndex = displayPrizes.findIndex((item) => String(item.prizeType || '').toUpperCase() === 'NONE')
  if (noneIndex >= 0) return noneIndex
  return Math.max(0, Math.floor(Math.random() * GRID_SIZE))
}

Page({
  data: {
    loading: false,
    drawing: false,
    points: 0,
    activities: [],
    currentActivityId: null,
    currentActivity: null,
    prizes: [],
    displayPrizes: [],
    activePrizeIndex: -1,
    resultPopupVisible: false,
    resultPopup: {
      isWin: false,
      prizeName: '',
      message: '',
      availablePoints: 0,
    },
  },

  onShow() {
    this.fetchData()
  },

  onUnload() {
    this.stopAnimationTimer()
  },

  stopAnimationTimer() {
    if (this.animationTimer) {
      clearTimeout(this.animationTimer)
      this.animationTimer = null
    }
  },

  async fetchData() {
    this.setData({ loading: true })
    try {
      const [activityRes, pointRes] = await Promise.all([getLotteryActivities(), getPointOverview()])
      const activities = Array.isArray(activityRes.data) ? activityRes.data : []
      const currentActivityId = activities.length ? activities[0].id : null
      this.setData({
        activities,
        currentActivityId,
        points: Number((pointRes.data || {}).availablePoints || 0),
      })
      if (currentActivityId) {
        await this.loadDetail(currentActivityId)
      } else {
        this.setData({
          currentActivity: null,
          prizes: [],
          displayPrizes: buildPrizeGrid([]),
          activePrizeIndex: -1,
        })
      }
    } catch (error) {
      showError((error && error.message) || '加载抽奖活动失败')
    } finally {
      this.setData({ loading: false })
    }
  },

  async loadDetail(activityId) {
    const detailRes = await getLotteryActivityDetail(activityId)
    const detail = detailRes.data || {}
    const prizes = Array.isArray(detail.prizes) ? detail.prizes : []
    this.setData({
      currentActivityId: activityId,
      currentActivity: detail,
      prizes,
      displayPrizes: buildPrizeGrid(prizes),
      activePrizeIndex: -1,
    })
  },

  async handleSwitchActivity(e) {
    const id = Number(e.currentTarget.dataset.id)
    if (!id || id === Number(this.data.currentActivityId) || this.data.drawing) return
    try {
      await this.loadDetail(id)
    } catch (error) {
      showError((error && error.message) || '切换活动失败')
    }
  },

  playDrawAnimation(targetIndex) {
    this.stopAnimationTimer()
    return new Promise((resolve) => {
      let step = 0
      let currentIndex = this.data.activePrizeIndex
      if (currentIndex < 0 || currentIndex >= GRID_SIZE) {
        currentIndex = -1
      }
      const offset = (targetIndex - currentIndex + GRID_SIZE) % GRID_SIZE
      const totalSteps = GRID_SIZE * 4 + offset
      const tick = () => {
        currentIndex = (currentIndex + 1) % GRID_SIZE
        this.setData({ activePrizeIndex: currentIndex })
        step += 1
        if (step >= totalSteps) {
          resolve()
          return
        }
        const progress = step / totalSteps
        const delay = progress < 0.65 ? 65 : Math.round(65 + (progress - 0.65) * 320)
        this.animationTimer = setTimeout(tick, delay)
      }
      tick()
    })
  },

  async handleDraw() {
    if (this.data.drawing || this.data.resultPopupVisible) return
    const activityId = this.data.currentActivityId
    if (!activityId) {
      showError('暂无可参与的抽奖活动')
      return
    }
    this.setData({ drawing: true })
    try {
      const response = await drawLottery({ activityId, requestId: buildRequestId() })
      const result = response.data || {}
      const targetIndex = findTargetIndex(result, this.data.displayPrizes)
      await this.playDrawAnimation(targetIndex)
      const availablePoints = Number(result.availablePoints || 0)
      const isWin = !!result.isWin
      this.setData({
        points: availablePoints,
        resultPopupVisible: true,
        resultPopup: {
          isWin,
          prizeName: result.prizeName || '神秘奖品',
          availablePoints,
          message: isWin
            ? '奖品已自动发放到账户，可在“我的记录”查看详情。'
            : '本次未中奖，再抽一次试试手气吧～',
        },
      })
      await this.loadDetail(activityId)
    } catch (error) {
      showError((error && error.message) || '抽奖失败，请稍后重试')
      this.setData({ activePrizeIndex: -1 })
    } finally {
      this.setData({ drawing: false })
    }
  },

  handleGoRecords() {
    go('/pages/lottery/records/index')
  },

  handleCloseResultPopup() {
    this.setData({ resultPopupVisible: false })
  },

  noop() {},
})
