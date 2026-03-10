const { getAddresses, createAddress, updateAddress } = require('../../../services/user.js')
const { showError, showSuccess } = require('../../../utils/helpers.js')

Page({
  data: {
    id: '',
    form: {
      name: '',
      phone: '',
      building: '',
      detail: '',
      tag: '',
      campusId: 1
    }
  },
  async onLoad(options) {
    const id = options.id || ''
    this.setData({ id })
    if (id) {
      const res = await getAddresses()
      const current = res.data.find((item) => `${item.id}` === `${id}`)
      if (current) this.setData({ form: current })
    }
  },
  handleInput(e) {
    const { field } = e.currentTarget.dataset
    this.setData({ [`form.${field}`]: e.detail.value })
  },
  async handleSubmit() {
    const { name, phone, building, detail } = this.data.form
    if (!name || !phone || !building || !detail) {
      showError('请完整填写地址信息')
      return
    }
    if (this.data.id) {
      await updateAddress(this.data.id, this.data.form)
      showSuccess('地址已更新')
    } else {
      await createAddress(this.data.form)
      showSuccess('地址已新增')
    }
    wx.navigateBack()
  }
})
