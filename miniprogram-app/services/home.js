const request = require('../utils/request.js')

function getHomeData() {
  return request({ url: '/home/index' })
}

function getCampuses() {
  return request({ url: '/base/campuses' })
}

function getNotices() {
  return request({ url: '/base/notices' })
}

module.exports = {
  getHomeData,
  getCampuses,
  getNotices
}
