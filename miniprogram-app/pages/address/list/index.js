const { getAddresses, deleteAddress, setDefaultAddress } = require('../../../services/user.js')
const { showSuccess, go } = require('../../../utils/helpers.js')

Page({
  data: { list: [] },
  onShow() {
    this.fetchData()
  },
  async fetchData() {
    const res = await getAddresses()
    this.setData({ list: res.data })
  },
  handleCreate() {
    go('/pages/address/form/index')
  },
  handleEdit(e) {
    go(`/pages/address/form/index?id=${e.currentTarget.dataset.id}`)
  },
  async handleDelete(e) {
    await deleteAddress(e.currentTarget.dataset.id)
    showSuccess('地址已删除')
    this.fetchData()
  },
  async handleDefault(e) {
    await setDefaultAddress(e.currentTarget.dataset.id)
    showSuccess('已设为默认地址')
    this.fetchData()
  }
})
