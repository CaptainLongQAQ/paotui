const { formatPrice, formatTime, mapOrderStatus } = require('./format.js')

function resolveStatusTone(status) {
  const toneMap = {
    WAIT_PAY: 'warn',
    WAIT_ACCEPT: 'info',
    ACCEPTED: 'brand',
    IN_PROGRESS: 'brand',
    WAIT_CONFIRM: 'gold',
    FINISHED: 'success',
    CANCELED: 'danger',
    AFTER_SALE: 'danger',
    REFUNDED: 'danger'
  }
  return toneMap[status] || 'info'
}

function getOrderActionCount(item = {}) {
  const status = item.status || ''
  let count = 1

  if (status === 'WAIT_PAY') {
    count += 1
  }
  if (status === 'WAIT_PAY' || status === 'WAIT_ACCEPT') {
    count += 1
  }
  if (status === 'WAIT_CONFIRM') {
    count += 1
  }
  if (status === 'FINISHED') {
    count += 1
  }
  if (status === 'FINISHED' || status === 'IN_PROGRESS' || status === 'WAIT_CONFIRM') {
    count += 1
  }

  return count
}

function buildOrderProgress(item = {}) {
  const status = item.status || ''
  const steps = [
    { key: 'placed', label: '提交订单' },
    { key: 'paid', label: '支付完成' },
    { key: 'accepted', label: '跑腿接单' },
    { key: 'progress', label: '配送履约' },
    { key: 'finished', label: '完成订单' }
  ]

  let doneIndex = -1
  let activeIndex = -1
  let note = '订单已进入处理中状态，请留意最新动态。'

  switch (status) {
    case 'WAIT_PAY':
      doneIndex = 0
      activeIndex = 1
      note = '订单已提交，请先完成支付，支付成功后系统会开始分配跑腿员。'
      break
    case 'WAIT_ACCEPT':
      doneIndex = 1
      activeIndex = 2
      note = '订单已支付，正在等待跑腿员接单，请稍候。'
      break
    case 'ACCEPTED':
      doneIndex = 2
      activeIndex = 3
      note = '跑腿员已接单，正在前往取件点，请保持电话畅通。'
      break
    case 'IN_PROGRESS':
      doneIndex = 2
      activeIndex = 3
      note = '跑腿员正在配送中，订单轨迹会实时同步更新。'
      break
    case 'WAIT_CONFIRM':
      doneIndex = 3
      activeIndex = 4
      note = '订单已送达，等待确认完成。'
      break
    case 'FINISHED':
      doneIndex = 4
      note = '订单已顺利完成，欢迎对本次服务进行评价。'
      break
    case 'AFTER_SALE':
      doneIndex = 4
      note = '订单正在售后处理中，请耐心等待处理结果。'
      break
    case 'REFUNDED':
      doneIndex = 4
      note = '订单已完成退款，资金将按原路径退回。'
      break
    case 'CANCELED':
      if (Number(item.payStatus || 0) === 1) {
        doneIndex = item.runnerId || item.runnerName ? 2 : 1
      } else {
        doneIndex = 0
      }
      note = '订单已取消，当前流程已终止。'
      break
    default:
      doneIndex = 0
      activeIndex = 1
      break
  }

  const progressSteps = steps.map((step, index) => {
    let state = 'pending'
    if (index <= doneIndex) {
      state = 'done'
    } else if (index === activeIndex) {
      state = 'active'
    }
    return {
      ...step,
      stepNo: index + 1,
      isLast: index === steps.length - 1,
      state,
      tailState: index < doneIndex ? 'done' : 'pending'
    }
  })

  return {
    progressSteps,
    progressSummary: mapOrderStatus(status),
    progressNote: note
  }
}

function withOrderDisplay(item = {}) {
  const actionCount = getOrderActionCount(item)
  const progress = buildOrderProgress(item)
  return {
    ...item,
    ...progress,
    actionCount,
    orderActionsClass: actionCount % 2 === 1 ? 'order-actions order-actions--align-right mt-24' : 'order-actions mt-24',
    statusTone: resolveStatusTone(item.status),
    statusText: mapOrderStatus(item.status),
    createdTimeText: formatTime(item.createdTime),
    expectTimeText: formatTime(item.expectTime),
    payAmountText: formatPrice(item.payAmount),
    runnerIncomeText: formatPrice(item.runnerIncomeAmount || item.payAmount),
    baseFeeText: formatPrice(item.baseFee),
    extraFeeText: formatPrice(item.extraFee),
    urgentFeeText: formatPrice(item.urgentFee),
    nightFeeText: formatPrice(item.nightFee),
    weightFeeText: formatPrice(item.weightFee),
    couponAmountText: formatPrice(item.couponAmount),
    totalAmountText: formatPrice(item.totalAmount)
  }
}

function withLogDisplay(item = {}) {
  return {
    ...item,
    timeText: formatTime(item.time || item.createdTime),
    statusText: mapOrderStatus(item.toStatus),
    tone: resolveStatusTone(item.toStatus)
  }
}

function withIncomeDisplay(item = {}) {
  const amount = Number(item.amount || 0)
  return {
    ...item,
    amount,
    amountText: formatPrice(amount),
    amountSign: amount >= 0 ? '+' : '',
    createdTimeText: formatTime(item.createdTime)
  }
}

function withFeeDisplay(fee = {}, options = {}) {
  const showExtraBreakdown = !!options.showExtraBreakdown
  return {
    ...fee,
    baseFeeText: formatPrice(fee.baseFee),
    urgentFeeText: formatPrice(fee.urgentFee),
    nightFeeText: formatPrice(fee.nightFee),
    weightFeeText: formatPrice(fee.weightFee),
    couponAmountText: formatPrice(fee.couponAmount),
    totalAmountText: formatPrice(fee.totalAmount),
    showExtraBreakdown
  }
}

module.exports = {
  withOrderDisplay,
  withLogDisplay,
  withIncomeDisplay,
  withFeeDisplay
}
