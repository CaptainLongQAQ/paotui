function showSuccess(title) {
  wx.showToast({ title, icon: 'success' })
}

function showError(title) {
  wx.showToast({ title, icon: 'none' })
}

function go(url) {
  wx.navigateTo({ url })
}

function switchTab(url) {
  wx.switchTab({ url })
}

module.exports = {
  showSuccess,
  showError,
  go,
  switchTab
}