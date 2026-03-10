const { formatPrice, formatTime, mapOrderStatus } = require('./format.js')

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

function withOrderDisplay(item = {}) {
  const actionCount = getOrderActionCount(item)
  return {
    ...item,
    actionCount,
    orderActionsClass: actionCount % 2 === 1 ? 'order-actions order-actions--align-right mt-24' : 'order-actions mt-24',
    statusText: mapOrderStatus(item.status),
    createdTimeText: formatTime(item.createdTime),
    expectTimeText: formatTime(item.expectTime),
    payAmountText: formatPrice(item.payAmount),
    runnerIncomeText: formatPrice(item.runnerIncomeAmount || item.payAmount),
    baseFeeText: formatPrice(item.baseFee),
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
    timeText: formatTime(item.time || item.createdTime)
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