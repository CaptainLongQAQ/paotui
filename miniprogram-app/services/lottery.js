const request = require('../utils/request.js')

function getLotteryActivities() {
  return request({ url: '/lottery/activities' })
}

function getLotteryActivityDetail(activityId) {
  return request({ url: `/lottery/activities/${activityId}` })
}

function drawLottery(data) {
  return request({ url: '/lottery/draw', method: 'POST', data })
}

function getMyLotteryRecords() {
  return request({ url: '/lottery/my-records' })
}

function getMyLotteryWins() {
  return request({ url: '/lottery/my-wins' })
}

module.exports = {
  getLotteryActivities,
  getLotteryActivityDetail,
  drawLottery,
  getMyLotteryRecords,
  getMyLotteryWins,
}

