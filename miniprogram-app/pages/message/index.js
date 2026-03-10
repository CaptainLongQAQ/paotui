const { getMessages, readMessage } = require('../../services/user.js')
Page({
  data: { list: [] },
  onShow() { this.fetchData() },
  async fetchData() {
    const res = await getMessages()
    this.setData({ list: res.data })
  },
  async handleRead(e) {
    await readMessage(e.currentTarget.dataset.id)
    this.fetchData()
  }
})
