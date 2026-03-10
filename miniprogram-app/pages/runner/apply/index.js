const { applyRunner } = require('../../../services/runner.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    form: { realName: '', phone: '', idCard: '', campusId: 1 }
  },
  handleInput(e) {
    const { field } = e.currentTarget.dataset
    this.setData({ [`form.${field}`]: e.detail.value })
  },
  async handleSubmit() {
    const { realName, phone, idCard } = this.data.form
    if (!realName || !phone || !idCard) {
      showError('请完整填写申请信息')
      return
    }
    await applyRunner(this.data.form)
    showSuccess('申请已提交，演示环境会自动审核通过')
    wx.navigateBack()
  }
})
