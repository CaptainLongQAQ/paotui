const { loginByWechat, ensureSession } = require('../../services/auth.js')
const { getToken, getProfile } = require('../../utils/store.js')

Page({
  data: {
    loading: false,
    profile: null,
    errorMessage: ''
  },
  onShow() {
    this.bootstrap()
  },
  async bootstrap() {
    const profile = getProfile()
    this.setData({ profile, errorMessage: '' })
    if (!getToken()) return
    try {
      const session = await ensureSession()
      if (session && session.user) {
        if (session.user.selectionCompleted) {
          wx.switchTab({ url: '/pages/home/index' })
        } else {
          wx.reLaunch({ url: '/pages/school/select/index' })
        }
      }
    } catch (error) {
      this.setData({ errorMessage: '\u767b\u5f55\u6001\u5931\u6548\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55' })
    }
  },
  handleQuickLogin() {
    if (this.data.loading) return
    if (!wx || !wx.getUserProfile) {
      const errorMessage = '\u5f53\u524d\u5fae\u4fe1\u7248\u672c\u4e0d\u652f\u6301\u4e00\u952e\u767b\u5f55'
      this.setData({ errorMessage })
      wx.showToast({ title: errorMessage, icon: 'none' })
      return
    }
    wx.getUserProfile({
      desc: '\u7528\u4e8e\u5b8c\u5584\u4f1a\u5458\u8d44\u6599',
      lang: 'zh_CN',
      success: async (res) => {
        const userInfo = (res && res.userInfo) || {}
        const nickname = (userInfo.nickName || '\u5fae\u4fe1\u7528\u6237').trim() || '\u5fae\u4fe1\u7528\u6237'
        const avatarUrl = userInfo.avatarUrl || ''
        const gender = typeof userInfo.gender === 'number' ? userInfo.gender : 0
        this.setData({ loading: true, errorMessage: '' })
        try {
          const result = await loginByWechat({ nickname, avatarUrl, gender })
          wx.showToast({ title: '\u767b\u5f55\u6210\u529f', icon: 'success' })
          const user = (result && result.user) || {}
          if (user.selectionCompleted) {
            wx.switchTab({ url: '/pages/home/index' })
          } else {
            wx.reLaunch({ url: '/pages/school/select/index' })
          }
        } catch (error) {
          const errorMessage = (error && (error.errMsg || error.message)) || '\u767b\u5f55\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5'
          this.setData({ errorMessage })
          wx.showToast({ title: errorMessage, icon: 'none' })
        } finally {
          this.setData({ loading: false })
        }
      },
      fail: (error) => {
        const canceled = !!(error && error.errMsg && error.errMsg.includes('cancel'))
        const errorMessage = canceled ? '\u5df2\u53d6\u6d88\u6388\u6743\u767b\u5f55' : '\u6388\u6743\u5931\u8d25\uff0c\u8bf7\u91cd\u8bd5'
        this.setData({ errorMessage })
        if (!canceled) {
          wx.showToast({ title: errorMessage, icon: 'none' })
        }
      }
    })
  },
  handleCancel() {
    wx.switchTab({ url: '/pages/home/index' })
  }
})
