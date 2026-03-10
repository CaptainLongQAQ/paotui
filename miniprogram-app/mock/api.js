const config = require('../config/index.js')

function now() {
  return new Date().toISOString()
}

function getDb() {
  let db = wx.getStorageSync(config.storageKeys.mockDb)
  if (!db) {
    db = {
      token: 'mock-token',
      campuses: [
        { id: 1, name: '主校区' },
        { id: 2, name: '北校区' }
      ],
      banners: [
        { id: 1, title: '新用户首单减 5 元', linkValue: '/pages/coupon/index' },
        { id: 2, title: '夜间服务开放中', linkValue: '/pages/order/create/index?type=custom' }
      ],
      notices: [
        { id: 1, title: '欢迎使用校园跑腿', content: '当前项目默认使用本地 mock 数据', publishTime: now() },
        { id: 2, title: '跑腿员招募中', content: '在跑腿员页面提交申请即可加入', publishTime: now() }
      ],
      serviceTypes: [
        { key: 'express', name: '快递代取', icon: '📦', desc: '取件码、站点、宿舍送达' },
        { key: 'takeout', name: '外卖代拿', icon: '🥡', desc: '商家取餐、宿舍送达' },
        { key: 'buy', name: '校园代买', icon: '🛍️', desc: '超市、水果、生活用品' },
        { key: 'delivery', name: '物品代送', icon: '🚚', desc: '校内物品快速送达' },
        { key: 'custom', name: '自定义跑腿', icon: '✨', desc: '自由描述个性化需求' }
      ],
      user: {
        id: 1,
        nickname: '校园用户',
        phone: '13800000000',
        avatar: '',
        campusId: 1
      },
      addresses: [
        { id: 1, name: '张同学', phone: '13800000000', campusId: 1, building: '1号宿舍楼', detail: 'A座 301', tag: '宿舍', isDefault: true },
        { id: 2, name: '李同学', phone: '13900000000', campusId: 1, building: '图书馆', detail: '一楼前台', tag: '学习', isDefault: false }
      ],
      coupons: [
        { id: 1, title: '首单优惠券', amount: 5, threshold: 20, status: 'UNUSED', expireTime: '2026-12-31 23:59' },
        { id: 2, title: '夜间服务券', amount: 3, threshold: 15, status: 'UNUSED', expireTime: '2026-12-31 23:59' }
      ],
      messages: [
        { id: 1, title: '欢迎使用校园跑腿', content: '现在支持快递代取、外卖代拿、校园代买等服务', readStatus: 0, createdTime: now() },
        { id: 2, title: '下单提醒', content: '支付成功后会自动进入待接单状态', readStatus: 0, createdTime: now() }
      ],
      orders: [
        {
          id: 1001,
          orderNo: 'YL20260308001',
          serviceType: 'express',
          serviceTypeName: '快递代取',
          title: '快递代取 · 菜鸟驿站',
          price: 6.5,
          couponAmount: 0,
          payAmount: 6.5,
          status: 'WAIT_PAY',
          pickupAddress: '菜鸟驿站 3 号窗口',
          deliveryAddress: '1号宿舍楼 A座 301',
          remark: '到了电话联系',
          createdTime: now(),
          logs: [{ title: '订单创建成功', time: now() }],
          detail: {},
          userId: 1,
          runnerId: null
        },
        {
          id: 1002,
          orderNo: 'YL20260308002',
          serviceType: 'takeout',
          serviceTypeName: '外卖代拿',
          title: '外卖代拿 · 二食堂门口',
          price: 5,
          couponAmount: 0,
          payAmount: 5,
          status: 'IN_PROGRESS',
          pickupAddress: '二食堂外卖架',
          deliveryAddress: '6号宿舍楼 502',
          remark: '骑手已到校',
          createdTime: now(),
          logs: [{ title: '已接单', time: now() }, { title: '配送中', time: now() }],
          detail: {},
          userId: 1,
          runnerId: 9001
        }
      ],
      complaints: [],
      comments: [],
      runner: {
        id: 9001,
        status: 'NOT_APPLIED',
        serviceStatus: 'OFF',
        realName: '',
        phone: '13800000000',
        idCard: '',
        campusId: 1
      },
      runnerIncomeRecords: [
        { id: 1, title: '快递代取收入', amount: 3.2, createdTime: now() },
        { id: 2, title: '外卖代拿收入', amount: 2.8, createdTime: now() }
      ]
    }
    saveDb(db)
  }
  return db
}

function saveDb(db) {
  wx.setStorageSync(config.storageKeys.mockDb, db)
}

function ok(data) {
  return Promise.resolve({ code: 0, message: 'success', data })
}

function parseUrl(rawUrl) {
  const query = {}
  const [path, queryString] = rawUrl.split('?')
  if (queryString) {
    queryString.split('&').forEach((pair) => {
      const [key, value] = pair.split('=')
      query[decodeURIComponent(key)] = decodeURIComponent(value || '')
    })
  }
  return { path, query }
}

function findOrder(db, orderId) {
  return db.orders.find((item) => `${item.id}` === `${orderId}`)
}

function calcPrice(data) {
  const baseMap = { express: 6, takeout: 5, buy: 8, delivery: 7, custom: 10 }
  const base = baseMap[data.serviceType] || 6
  const nightFee = data.isNight ? 2 : 0
  const weightFee = Number(data.weight || 0) > 5 ? 2 : 0
  const urgentFee = data.isUrgent ? 3 : 0
  const couponAmount = Number(data.couponAmount || 0)
  const total = Math.max(base + nightFee + weightFee + urgentFee - couponAmount, 0)
  return { baseFee: base, nightFee, weightFee, urgentFee, couponAmount, totalAmount: total }
}

function request({ url, method = 'GET', data = {} }) {
  const db = getDb()
  const { path, query } = parseUrl(url)
  const upperMethod = method.toUpperCase()

  if (path === '/auth/wechat-login' && upperMethod === 'POST') return ok({ token: db.token, userInfo: db.user })
  if (path === '/auth/me' && upperMethod === 'GET') return ok(db.user)
  if (path === '/auth/logout' && upperMethod === 'POST') return ok(true)

  if (path === '/home/index' && upperMethod === 'GET') {
    return ok({
      banners: db.banners,
      notices: db.notices,
      serviceTypes: db.serviceTypes,
      campus: db.campuses[0],
      stats: {
        processingOrders: db.orders.filter((item) => ['WAIT_ACCEPT', 'ACCEPTED', 'IN_PROGRESS', 'WAIT_CONFIRM'].includes(item.status)).length,
        coupons: db.coupons.filter((item) => item.status === 'UNUSED').length
      }
    })
  }
  if (path === '/base/campuses' && upperMethod === 'GET') return ok(db.campuses)
  if (path === '/base/notices' && upperMethod === 'GET') return ok(db.notices)

  if (path === '/user/profile' && upperMethod === 'GET') return ok(db.user)
  if (path === '/user/profile' && upperMethod === 'PUT') {
    db.user = { ...db.user, ...data }
    saveDb(db)
    return ok(db.user)
  }
  if (path === '/user/addresses' && upperMethod === 'GET') return ok(db.addresses)
  if (path === '/user/addresses' && upperMethod === 'POST') {
    const created = { id: Date.now(), isDefault: db.addresses.length === 0, ...data }
    if (created.isDefault) db.addresses = db.addresses.map((item) => ({ ...item, isDefault: false }))
    db.addresses.unshift(created)
    saveDb(db)
    return ok(created)
  }
  const addressMatch = path.match(/^\/user\/addresses\/(\d+)$/)
  if (addressMatch && upperMethod === 'PUT') {
    const addressId = Number(addressMatch[1])
    db.addresses = db.addresses.map((item) => (item.id === addressId ? { ...item, ...data } : item))
    saveDb(db)
    return ok(true)
  }
  if (addressMatch && upperMethod === 'DELETE') {
    const addressId = Number(addressMatch[1])
    db.addresses = db.addresses.filter((item) => item.id !== addressId)
    if (!db.addresses.some((item) => item.isDefault) && db.addresses[0]) db.addresses[0].isDefault = true
    saveDb(db)
    return ok(true)
  }
  const defaultAddressMatch = path.match(/^\/user\/addresses\/(\d+)\/default$/)
  if (defaultAddressMatch && upperMethod === 'PUT') {
    const addressId = Number(defaultAddressMatch[1])
    db.addresses = db.addresses.map((item) => ({ ...item, isDefault: item.id === addressId }))
    saveDb(db)
    return ok(true)
  }
  if (path === '/coupon/my' && upperMethod === 'GET') return ok(db.coupons)
  if (path === '/message/list' && upperMethod === 'GET') return ok(db.messages)
  const messageReadMatch = path.match(/^\/message\/(\d+)\/read$/)
  if (messageReadMatch && upperMethod === 'PUT') {
    const messageId = Number(messageReadMatch[1])
    db.messages = db.messages.map((item) => (item.id === messageId ? { ...item, readStatus: 1 } : item))
    saveDb(db)
    return ok(true)
  }

  if (path === '/order/calc-fee' && upperMethod === 'POST') return ok(calcPrice(data))
  if (/^\/order\/(express|takeout|buy|delivery|custom)$/.test(path) && upperMethod === 'POST') {
    const type = path.split('/').pop()
    const priceInfo = calcPrice({ ...data, serviceType: type, couponAmount: data.couponAmount || 0 })
    const serviceMap = { express: '快递代取', takeout: '外卖代拿', buy: '校园代买', delivery: '物品代送', custom: '自定义跑腿' }
    const order = {
      id: Date.now(),
      orderNo: `YL${Date.now()}`,
      serviceType: type,
      serviceTypeName: serviceMap[type],
      title: `${serviceMap[type]} · ${data.pickupAddress || data.pickupLocation || '待处理'}`,
      price: priceInfo.totalAmount,
      couponAmount: Number(data.couponAmount || 0),
      payAmount: priceInfo.totalAmount,
      status: 'WAIT_PAY',
      pickupAddress: data.pickupAddress || data.pickupLocation || '',
      deliveryAddress: data.deliveryAddress || '',
      remark: data.remark || '',
      weight: data.weight || '',
      createdTime: now(),
      logs: [{ title: '订单创建成功', time: now() }],
      detail: data,
      userId: db.user.id,
      runnerId: null
    }
    db.orders.unshift(order)
    saveDb(db)
    return ok(order)
  }
  if (path === '/order/my' && upperMethod === 'GET') {
    const status = query.status || 'ALL'
    const list = status === 'ALL' ? db.orders : db.orders.filter((item) => item.status === status)
    return ok(list)
  }
  const orderDetailMatch = path.match(/^\/order\/(\d+)$/)
  if (orderDetailMatch && upperMethod === 'GET') return ok(findOrder(db, orderDetailMatch[1]))
  const orderLogMatch = path.match(/^\/order\/(\d+)\/logs$/)
  if (orderLogMatch && upperMethod === 'GET') {
    const order = findOrder(db, orderLogMatch[1])
    return ok(order ? order.logs : [])
  }
  const orderCancelMatch = path.match(/^\/order\/(\d+)\/cancel$/)
  if (orderCancelMatch && upperMethod === 'POST') {
    const order = findOrder(db, orderCancelMatch[1])
    order.status = 'CANCELED'
    order.logs.unshift({ title: '用户取消订单', time: now() })
    saveDb(db)
    return ok(true)
  }
  const orderConfirmMatch = path.match(/^\/order\/(\d+)\/confirm$/)
  if (orderConfirmMatch && upperMethod === 'POST') {
    const order = findOrder(db, orderConfirmMatch[1])
    order.status = 'FINISHED'
    order.logs.unshift({ title: '用户确认完成', time: now() })
    if (order.runnerId && !db.runnerIncomeRecords.some((item) => item.orderId === order.id)) {
      db.runnerIncomeRecords.unshift({ id: Date.now(), orderId: order.id, title: `${order.serviceTypeName}收入`, amount: Number((order.payAmount * 0.5).toFixed(2)), createdTime: now() })
    }
    saveDb(db)
    return ok(true)
  }
  const orderRecreateMatch = path.match(/^\/order\/(\d+)\/recreate$/)
  if (orderRecreateMatch && upperMethod === 'POST') return ok(findOrder(db, orderRecreateMatch[1]))
  if (path === '/pay/create' && upperMethod === 'POST') {
    const order = findOrder(db, data.orderId)
    order.status = 'WAIT_ACCEPT'
    order.logs.unshift({ title: '支付成功，等待跑腿员接单', time: now() })
    saveDb(db)
    return ok({ paid: true, orderId: order.id })
  }
  const cancelUnpaidMatch = path.match(/^\/pay\/cancel-unpaid\/(\d+)$/)
  if (cancelUnpaidMatch && upperMethod === 'POST') {
    const order = findOrder(db, cancelUnpaidMatch[1])
    order.status = 'CANCELED'
    order.logs.unshift({ title: '未支付订单已取消', time: now() })
    saveDb(db)
    return ok(true)
  }
  if (path === '/comment' && upperMethod === 'POST') {
    db.comments.unshift({ id: Date.now(), ...data, createdTime: now() })
    saveDb(db)
    return ok(true)
  }
  if (path === '/complaint' && upperMethod === 'POST') {
    const complaint = { id: Date.now(), ...data, createdTime: now(), status: 'PENDING' }
    db.complaints.unshift(complaint)
    const order = findOrder(db, data.orderId)
    if (order) {
      order.status = 'AFTER_SALE'
      order.logs.unshift({ title: '用户发起售后投诉', time: now() })
    }
    saveDb(db)
    return ok(complaint)
  }

  if (path === '/runner/status' && upperMethod === 'GET') return ok({ status: db.runner.status, serviceStatus: db.runner.serviceStatus })
  if (path === '/runner/apply/detail' && upperMethod === 'GET') return ok(db.runner)
  if (path === '/runner/apply' && upperMethod === 'POST') {
    db.runner = { ...db.runner, ...data, status: 'APPROVED', serviceStatus: 'ON' }
    saveDb(db)
    return ok(db.runner)
  }
  if (path === '/runner/order-hall' && upperMethod === 'GET') return ok(db.orders.filter((item) => item.status === 'WAIT_ACCEPT' && !item.runnerId))
  const runnerAcceptMatch = path.match(/^\/runner\/orders\/(\d+)\/accept$/)
  if (runnerAcceptMatch && upperMethod === 'POST') {
    const order = findOrder(db, runnerAcceptMatch[1])
    order.status = 'ACCEPTED'
    order.runnerId = db.runner.id
    order.logs.unshift({ title: '跑腿员已接单', time: now() })
    saveDb(db)
    return ok(true)
  }
  if (path === '/runner/orders' && upperMethod === 'GET') return ok(db.orders.filter((item) => item.runnerId === db.runner.id))
  const runnerOrderMatch = path.match(/^\/runner\/orders\/(\d+)$/)
  if (runnerOrderMatch && upperMethod === 'GET') return ok(findOrder(db, runnerOrderMatch[1]))
  const runnerActionMatch = path.match(/^\/runner\/orders\/(\d+)\/(pickup|delivering|delivered|exception)$/)
  if (runnerActionMatch && upperMethod === 'POST') {
    const order = findOrder(db, runnerActionMatch[1])
    const action = runnerActionMatch[2]
    const map = {
      pickup: { status: 'IN_PROGRESS', title: '跑腿员已取货' },
      delivering: { status: 'IN_PROGRESS', title: '跑腿员配送中' },
      delivered: { status: 'WAIT_CONFIRM', title: '已送达，等待用户确认' },
      exception: { status: 'AFTER_SALE', title: '跑腿员上报异常' }
    }
    order.status = map[action].status
    order.logs.unshift({ title: map[action].title, time: now() })
    saveDb(db)
    return ok(true)
  }
  if (path === '/runner/income/overview' && upperMethod === 'GET') {
    const total = db.runnerIncomeRecords.reduce((sum, item) => sum + Number(item.amount || 0), 0)
    return ok({ totalIncome: total.toFixed(2), withdrawable: total.toFixed(2), orderCount: db.orders.filter((item) => item.runnerId === db.runner.id).length })
  }
  if (path === '/runner/income/list' && upperMethod === 'GET') return ok(db.runnerIncomeRecords)
  if (path === '/runner/profile' && upperMethod === 'GET') return ok(db.runner)
  if (path === '/runner/profile/service-status' && upperMethod === 'PUT') {
    db.runner.serviceStatus = data.serviceStatus || 'OFF'
    saveDb(db)
    return ok(true)
  }

  return Promise.reject({ code: 404, message: `未实现的 Mock 接口: ${upperMethod} ${path}` })
}

module.exports = {
  request
}
