const config = {
  baseUrl: 'http://127.0.0.1:8080',
  apiPrefix: '/api/app',
  useMock: false,
  requestTimeout: 15000,
  tunnelHeaders: {
    'ngrok-skip-browser-warning': 'true'
  },
  storageKeys: {
    token: 'yule_app_token',
    profile: 'yule_app_profile',
    mockDb: 'yule_app_mock_db'
  }
}   

module.exports = config
