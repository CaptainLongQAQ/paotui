const config = require('../config/index.js')
const { getToken } = require('./store.js')
const mockApi = require('../mock/api.js')

function buildExtraHeaders(requestUrl) {
  if (!requestUrl || typeof requestUrl !== 'string') {
    return {}
  }
  if (requestUrl.includes('.ngrok-free.dev') || requestUrl.includes('.ngrok.app')) {
    return {
      ...(config.tunnelHeaders || {})
    }
  }
  return {}
}

function normalizePayload(rawData) {
  if (rawData && typeof rawData === 'object') {
    return rawData
  }

  if (typeof rawData === 'string') {
    const text = rawData.trim()
    if (!text) {
      return {}
    }
    try {
      return JSON.parse(text)
    } catch (error) {
      return {
        code: -1,
        message: text.startsWith('<')
          ? '接口返回了 HTML 内容，通常是服务器网关或反向代理未正确转发 /api/app 请求'
          : '接口返回的不是合法 JSON 数据，请检查服务器返回格式',
        rawData: text.slice(0, 200)
      }
    }
  }

  return {}
}

function getErrorMessage(payload, statusCode) {
  if (payload && payload.message) {
    return payload.message
  }
  if (statusCode >= 500) {
    return '后端服务异常，请稍后重试'
  }
  if (statusCode >= 400) {
    return `请求失败（${statusCode}）`
  }
  return '请求失败，请稍后重试'
}

function handleBusinessRedirect(error) {
  if (!error) return
  if (error.statusCode === 401) {
    wx.reLaunch({ url: '/pages/login/index' })
    return
  }
  if (error.code === 409 && /学校|校区/.test(error.message || '')) {
    wx.reLaunch({ url: '/pages/school/select/index' })
  }
}

function request(options = {}) {
  const { url, method = 'GET', data = {}, header = {} } = options
  const requestUrl = `${config.baseUrl}${config.apiPrefix}${url}`

  if (config.useMock) {
    return mockApi.request({ url, method, data, header })
  }

  return new Promise((resolve, reject) => {
    wx.request({
      url: requestUrl,
      method,
      data,
      timeout: config.requestTimeout,
      header: {
        Authorization: getToken() ? `Bearer ${getToken()}` : '',
        'content-type': 'application/json',
        ...buildExtraHeaders(requestUrl),
        ...header
      },
      success(res) {
        const payload = normalizePayload(res.data)
        const success = res.statusCode >= 200 && res.statusCode < 300 && (payload.code === 0 || payload.code === 200)
        if (success) {
          resolve(payload)
          return
        }
        const error = {
          ...payload,
          statusCode: res.statusCode,
          requestUrl,
          message: getErrorMessage(payload, res.statusCode)
        }
        wx.showToast({ title: error.message, icon: 'none' })
        handleBusinessRedirect(error)
        reject(error)
      },
      fail(error) {
        const timeout = error && error.errMsg && error.errMsg.includes('timeout')
        const message = timeout ? '请求超时，请检查后端服务是否可用' : '网络连接失败，请稍后重试'
        const wrappedError = { ...error, message }
        wx.showToast({ title: message, icon: 'none' })
        reject(wrappedError)
      }
    })
  })
}

module.exports = request
