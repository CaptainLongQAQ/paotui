const request = require('../utils/request.js')

function getProfile() {
  return request({ url: '/user/profile' })
}

function updateProfile(data) {
  return request({ url: '/user/profile', method: 'PUT', data })
}

function selectCampus(data) {
  return request({ url: '/user/select-campus', method: 'PUT', data })
}

function getAddresses() {
  return request({ url: '/user/addresses' })
}

function createAddress(data) {
  return request({ url: '/user/addresses', method: 'POST', data })
}

function updateAddress(id, data) {
  return request({ url: `/user/addresses/${id}`, method: 'PUT', data })
}

function deleteAddress(id) {
  return request({ url: `/user/addresses/${id}`, method: 'DELETE' })
}

function setDefaultAddress(id) {
  return request({ url: `/user/addresses/${id}/default`, method: 'PUT' })
}

function getCoupons() {
  return request({ url: '/coupon/my' })
}

function getMessages() {
  return request({ url: '/message/list' })
}

function readMessage(id) {
  return request({ url: `/message/${id}/read`, method: 'PUT' })
}

module.exports = {
  getProfile,
  updateProfile,
  selectCampus,
  getAddresses,
  createAddress,
  updateAddress,
  deleteAddress,
  setDefaultAddress,
  getCoupons,
  getMessages,
  readMessage
}
