const request = require('../utils/request.js')

function calcFee(data) {
  return request({ url: '/order/calc-fee', method: 'POST', data })
}

function createOrder(type, data) {
  return request({
    url: `/order/${type}`,
    method: 'POST',
    data
  })
}

function getOrderList(params = {}) {
  const query = params.status ? `?status=${params.status}` : ''
  return request({ url: `/order/my${query}` })
}

function getOrderDetail(orderId) {
  return request({ url: `/order/${orderId}` })
}

function getOrderLogs(orderId) {
  return request({ url: `/order/${orderId}/logs` })
}

function cancelOrder(orderId) {
  return request({ url: `/order/${orderId}/cancel`, method: 'POST' })
}

function confirmOrder(orderId) {
  return request({ url: `/order/${orderId}/confirm`, method: 'POST' })
}

function recreateOrder(orderId) {
  return request({ url: `/order/${orderId}/recreate`, method: 'POST' })
}

function payCreate(data) {
  return request({ url: '/pay/create', method: 'POST', data })
}

function cancelUnpaid(orderId) {
  return request({ url: `/pay/cancel-unpaid/${orderId}`, method: 'POST' })
}

function submitComment(data) {
  return request({ url: '/comment', method: 'POST', data })
}

function submitComplaint(data) {
  return request({ url: '/complaint', method: 'POST', data })
}

module.exports = {
  calcFee,
  createOrder,
  getOrderList,
  getOrderDetail,
  getOrderLogs,
  cancelOrder,
  confirmOrder,
  recreateOrder,
  payCreate,
  cancelUnpaid,
  submitComment,
  submitComplaint
}
