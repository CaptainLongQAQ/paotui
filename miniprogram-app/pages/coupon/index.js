const { getCoupons } = require('../../services/user.js')
Page({
  data: { list: [] },
  async onShow() {
    const res = await getCoupons()
    this.setData({ list: res.data })
  }
})
