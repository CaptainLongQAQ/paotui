const { getProfile } = require('./utils/store.js')

App({
  globalData: {
    user: null,
    runnerStatus: 'NOT_APPLIED',
    currentCampusId: 1,
    orderListPreset: null,
  },
  onLaunch() {
    this.globalData.user = getProfile()
  },
})
