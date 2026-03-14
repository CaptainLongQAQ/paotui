const request = require('../utils/request.js')

function getPointOverview() {
  return request({ url: '/points/overview' })
}

function getPointRecords(params = {}) {
  const pageNum = params.pageNum || 1
  const pageSize = params.pageSize || 20
  return request({ url: `/points/records?pageNum=${pageNum}&pageSize=${pageSize}` })
}

function getSignInStatus() {
  return request({ url: '/signin/status' })
}

function signIn() {
  return request({ url: '/signin', method: 'POST' })
}

function getSignInRecords(limit = 7) {
  return request({ url: `/signin/records?limit=${limit}` })
}

module.exports = {
  getPointOverview,
  getPointRecords,
  getSignInStatus,
  signIn,
  getSignInRecords,
}
