const request = require('../utils/request.js')

function getRunnerStatus() {
  return request({ url: '/runner/status' })
}

function applyRunner(data) {
  return request({ url: '/runner/apply', method: 'POST', data })
}

function getRunnerApplyDetail() {
  return request({ url: '/runner/apply/detail' })
}

function getOrderHall() {
  return request({ url: '/runner/order-hall' })
}

function acceptOrder(orderId) {
  return request({ url: `/runner/orders/${orderId}/accept`, method: 'POST' })
}

function getRunnerOrders() {
  return request({ url: '/runner/orders' })
}

function getRunnerOrderDetail(orderId) {
  return request({ url: `/runner/orders/${orderId}` })
}

function updateRunnerOrder(orderId, action, data = {}) {
  return request({ url: `/runner/orders/${orderId}/${action}`, method: 'POST', data })
}

function getRunnerIncomeOverview() {
  return request({ url: '/runner/income/overview' })
}

function getRunnerIncomeList() {
  return request({ url: '/runner/income/list' })
}

function applyRunnerWithdraw(data) {
  return request({ url: '/runner/income/withdraw', method: 'POST', data })
}

function getRunnerProfile() {
  return request({ url: '/runner/profile' })
}

function updateServiceStatus(data) {
  return request({ url: '/runner/profile/service-status', method: 'PUT', data })
}

module.exports = {
  getRunnerStatus,
  applyRunner,
  getRunnerApplyDetail,
  getOrderHall,
  acceptOrder,
  getRunnerOrders,
  getRunnerOrderDetail,
  updateRunnerOrder,
  getRunnerIncomeOverview,
  getRunnerIncomeList,
  applyRunnerWithdraw,
  getRunnerProfile,
  updateServiceStatus
}
