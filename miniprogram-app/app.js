const { getProfile } = require('./utils/store.js')

App({
  globalData: {
    user: null,
    runnerStatus: 'NOT_APPLIED',
    currentCampusId: null,
    currentSchoolId: null,
    orderListPreset: null,
  },
  onLaunch() {
    const profile = getProfile()
    this.globalData.user = profile
    this.globalData.currentCampusId = profile && profile.campusId ? profile.campusId : null
    this.globalData.currentSchoolId = profile && profile.schoolId ? profile.schoolId : null
  },
})
