const request = require('../utils/request.js')

function getHomeData() {
  return request({ url: '/home/index' })
}

function getCampuses() {
  return request({ url: '/base/campuses' })
}

function getSchools() {
  return request({ url: '/base/schools' })
}

function getCampusesBySchool(schoolId) {
  const query = schoolId ? `?schoolId=${schoolId}` : ''
  return request({ url: `/base/campuses${query}` })
}

function getNotices() {
  return request({ url: '/base/notices' })
}

module.exports = {
  getHomeData,
  getSchools,
  getCampuses,
  getCampusesBySchool,
  getNotices
}
