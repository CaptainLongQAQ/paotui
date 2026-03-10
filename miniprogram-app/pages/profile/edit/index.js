const { getProfile, updateProfile } = require('../../../services/user.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    form: { nickname: '', phone: '' }
  },
  async onShow() {
    const res = await getProfile()
    this.setData({ form: res.data })
  },
  handleInput(e) {
    const { field } = e.currentTarget.dataset
    this.setData({ [`form.${field}`]: e.detail.value })
  },
  async handleSubmit() {
    if (!this.data.form.nickname || !this.data.form.phone) {
      showError('请完整填写资料')
      return
    }
    await updateProfile(this.data.form)
    showSuccess('资料已更新')
    wx.navigateBack()
  }
})
