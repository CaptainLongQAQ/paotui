const config = require('../config/index.js')
const request = require('../utils/request.js')
const { getToken, setToken, setProfile, clearProfile, clearToken } = require('../utils/store.js')

function getWechatCode() {
  return new Promise((resolve, reject) => {
    if (!wx || !wx.login) {
      reject(new Error('\u5f53\u524d\u73af\u5883\u4e0d\u652f\u6301\u5fae\u4fe1\u767b\u5f55'))
      return
    }
    wx.login({
      success(res) {
        if (res.code) {
          resolve(res.code)
          return
        }
        reject(new Error('\u672a\u83b7\u53d6\u5230\u5fae\u4fe1\u767b\u5f55\u51ed\u8bc1'))
      },
      fail(error) {
        reject(error)
      }
    })
  })
}

function uploadAvatar(filePath) {
  if (!filePath) {
    return Promise.resolve('')
  }
  if (config.useMock) {
    return Promise.resolve(filePath)
  }
  return new Promise((resolve, reject) => {
    const uploadUrl = `${config.baseUrl}${config.apiPrefix}/public/avatar/upload`
    const extraHeaders = uploadUrl.includes('.ngrok-free.dev') || uploadUrl.includes('.ngrok.app')
      ? { ...(config.tunnelHeaders || {}) }
      : {}
    wx.uploadFile({
      url: uploadUrl,
      filePath,
      name: 'file',
      timeout: config.requestTimeout,
      header: extraHeaders,
      success(res) {
        let payload = {}
        try {
          payload = JSON.parse(res.data || '{}')
        } catch (error) {
          reject({ message: '\u5934\u50cf\u4e0a\u4f20\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5' })
          return
        }
        const success = res.statusCode >= 200 && res.statusCode < 300 && (payload.code === 0 || payload.code === 200)
        if (success) {
          const url = payload.data && (payload.data.url || payload.data.path)
          resolve(url || '')
          return
        }
        reject({ ...payload, message: payload.message || '\u5934\u50cf\u4e0a\u4f20\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5' })
      },
      fail(error) {
        const timeout = error && error.errMsg && error.errMsg.includes('timeout')
        const message = timeout
          ? '\u5934\u50cf\u4e0a\u4f20\u8d85\u65f6\uff0c\u8bf7\u68c0\u67e5\u540e\u7aef\u670d\u52a1\u662f\u5426\u542f\u52a8'
          : '\u5934\u50cf\u4e0a\u4f20\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5'
        reject({ ...error, message })
      }
    })
  })
}

function wechatLogin(payload = {}) {
  return request({
    url: '/auth/wechat-login',
    method: 'POST',
    data: payload
  }).then((res) => {
    const token = res.data.token
    const user = res.data.userInfo
    setToken(token)
    setProfile(user)
    return { token, user }
  })
}

function loginByWechat(profile = {}) {
  const nickname = (profile.nickname || '').trim() || '\u5fae\u4fe1\u7528\u6237'
  const gender = typeof profile.gender === 'number' ? profile.gender : 0
  const avatarFromProfile = (profile.avatarUrl || '').trim()
  const avatarTask = profile.avatarFilePath
    ? uploadAvatar(profile.avatarFilePath).catch(() => avatarFromProfile)
    : Promise.resolve(avatarFromProfile)

  return Promise.all([getWechatCode(), avatarTask]).then(([code, avatarUrl]) => {
    return wechatLogin({
      code,
      nickname,
      avatarUrl,
      gender,
    })
  })
}

function ensureSession() {
  if (getToken()) {
    return request({ url: '/auth/me' }).then((res) => {
      setProfile(res.data)
      return { token: getToken(), user: res.data }
    }).catch(() => {
      clearToken()
      clearProfile()
      return null
    })
  }
  return Promise.resolve(null)
}

function logout() {
  return request({ url: '/auth/logout', method: 'POST' }).finally(() => {
    clearToken()
    clearProfile()
  })
}

module.exports = {
  wechatLogin,
  loginByWechat,
  ensureSession,
  logout
}
