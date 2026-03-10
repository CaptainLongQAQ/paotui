const config = require('../config/index.js')

function getToken() {
  return wx.getStorageSync(config.storageKeys.token) || ''
}

function setToken(token) {
  wx.setStorageSync(config.storageKeys.token, token)
}

function clearToken() {
  wx.removeStorageSync(config.storageKeys.token)
}

function getProfile() {
  return wx.getStorageSync(config.storageKeys.profile) || null
}

function setProfile(profile) {
  wx.setStorageSync(config.storageKeys.profile, profile)
}

function clearProfile() {
  wx.removeStorageSync(config.storageKeys.profile)
}

module.exports = {
  getToken,
  setToken,
  clearToken,
  getProfile,
  setProfile,
  clearProfile
}
