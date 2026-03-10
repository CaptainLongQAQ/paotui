const { getAddresses, getCoupons } = require('../../../services/user.js')
const { calcFee, createOrder } = require('../../../services/order.js')
const { showError, showSuccess, go } = require('../../../utils/helpers.js')
const { withFeeDisplay } = require('../../../utils/view.js')

const WEIGHT_FEE_THRESHOLD = 5

const SERVICE_META = {
  express: {
    title: '快递代取',
    pickupLabel: '取件地点',
    pickupPlaceholder: '例如：菜鸟驿站、快递柜',
    extraLabel: '取件码',
    extraPlaceholder: '填写快递取件码，便于跑腿员取件'
  },
  takeout: {
    title: '外卖代拿',
    pickupLabel: '取餐地点',
    pickupPlaceholder: '例如：二食堂外卖架',
    extraLabel: '取餐码',
    extraPlaceholder: '填写商家取餐码或尾号'
  },
  buy: {
    title: '校园代买',
    pickupLabel: '购买地点',
    pickupPlaceholder: '例如：校内超市、便利店',
    extraLabel: '购买清单',
    extraPlaceholder: '填写商品名称、数量或品牌偏好'
  },
  delivery: {
    title: '物品代送',
    pickupLabel: '取物地点',
    pickupPlaceholder: '例如：宿舍楼门口、图书馆一楼',
    extraLabel: '物品说明',
    extraPlaceholder: '填写物品名称或注意事项'
  },
  custom: {
    title: '自定义跑腿',
    pickupLabel: '任务起点',
    pickupPlaceholder: '例如：图书馆门口',
    extraLabel: '需求说明',
    extraPlaceholder: '尽量描述清楚跑腿需求和限制条件'
  }
}

function toNumber(value, defaultValue = 0) {
  const result = Number(value)
  return Number.isFinite(result) ? result : defaultValue
}

Page({
  data: {
    type: 'express',
    meta: SERVICE_META.express,
    usePickupCodeField: true,
    showGoodsDescField: false,
    form: {
      pickupAddress: '',
      deliveryAddress: '',
      pickupCode: '',
      goodsDesc: '',
      weight: '1',
      remark: '',
      isUrgent: false,
      isNight: false,
      couponAmount: 0,
      baseFee: '5',
      urgentFee: '2'
    },
    addresses: [],
    coupons: [],
    selectedCouponText: '不使用优惠券',
    feeInfo: {
      totalAmount: 5,
      baseFee: 5,
      urgentFee: 0,
      nightFee: 0,
      weightFee: 0,
      couponAmount: 0,
      baseFeeText: '5.00',
      urgentFeeText: '0.00',
      nightFeeText: '0.00',
      weightFeeText: '0.00',
      couponAmountText: '0.00',
      totalAmountText: '5.00',
      showExtraBreakdown: false
    }
  },
  async onLoad(options) {
    const type = options.type || 'express'
    this.setData({
      type,
      meta: SERVICE_META[type] || SERVICE_META.express,
      usePickupCodeField: type === 'express' || type === 'takeout',
      showGoodsDescField: !(type === 'express' || type === 'takeout')
    })
    await this.fetchBaseData()
    this.applyDefaultAddress()
    this.scheduleCalcFee()
  },
  onUnload() {
    if (this.calcTimer) {
      clearTimeout(this.calcTimer)
    }
  },
  async fetchBaseData() {
    const [addressRes, couponRes] = await Promise.all([getAddresses(), getCoupons()])
    this.setData({
      addresses: addressRes.data || [],
      coupons: (couponRes.data || []).filter((item) => item.status === 'UNUSED')
    })
  },
  applyDefaultAddress() {
    const defaultAddress = this.data.addresses.find((item) => item.isDefault)
    if (!defaultAddress) return
    this.setData({
      'form.deliveryAddress': `${defaultAddress.building || ''} ${defaultAddress.detail || ''}`.trim()
    })
  },
  buildFeePayload() {
    return {
      ...this.data.form,
      weight: toNumber(this.data.form.weight || 1, 1),
      couponAmount: toNumber(this.data.form.couponAmount || 0, 0),
      baseFee: toNumber(this.data.form.baseFee || 0, 0),
      urgentFee: toNumber(this.data.form.urgentFee || 0, 0),
      serviceType: this.data.type
    }
  },
  calcLocalFee(payload) {
    const baseFee = toNumber(payload.baseFee || 0, 0)
    const urgentFee = payload.isUrgent ? toNumber(payload.urgentFee || 2, 2) : 0
    const nightFee = payload.isNight ? 2 : 0
    const weightFee = toNumber(payload.weight || 0, 0) > WEIGHT_FEE_THRESHOLD ? 2 : 0
    const couponAmount = toNumber(payload.couponAmount || 0, 0)
    const totalAmount = Math.max(baseFee + urgentFee + nightFee + weightFee - couponAmount, 0)
    return {
      baseFee,
      urgentFee,
      nightFee,
      weightFee,
      couponAmount,
      totalAmount
    }
  },
  updateFeeInfo(fee) {
    const showExtraBreakdown = Number(fee.urgentFee || 0) > 0
      || Number(fee.nightFee || 0) > 0
      || Number(fee.weightFee || 0) > 0
      || Number(fee.couponAmount || 0) > 0
    this.setData({
      feeInfo: withFeeDisplay(fee || {}, { showExtraBreakdown })
    })
  },
  scheduleCalcFee() {
    const payload = this.buildFeePayload()
    this.updateFeeInfo(this.calcLocalFee(payload))

    if (this.calcTimer) {
      clearTimeout(this.calcTimer)
    }

    this.calcTimer = setTimeout(() => {
      this.handleCalcFee()
    }, 220)
  },
  handleInput(e) {
    const { field } = e.currentTarget.dataset
    const value = e && e.detail && typeof e.detail === 'object' && Object.prototype.hasOwnProperty.call(e.detail, 'value')
      ? e.detail.value
      : e.detail
    this.setData({ [`form.${field}`]: value }, () => {
      if (['weight', 'baseFee', 'urgentFee', 'couponAmount'].includes(field)) {
        this.scheduleCalcFee()
      }
    })
  },
  handleToggle(e) {
    const { field } = e.currentTarget.dataset
    const value = e && e.detail && typeof e.detail === 'object' && Object.prototype.hasOwnProperty.call(e.detail, 'value')
      ? e.detail.value
      : e.detail
    this.setData({ [`form.${field}`]: value }, () => this.scheduleCalcFee())
  },
  handleUseDefaultAddress() {
    this.applyDefaultAddress()
  },
  handleChooseCoupon() {
    if (!this.data.coupons.length) {
      showError('当前没有可用优惠券')
      return
    }
    wx.showActionSheet({
      itemList: ['不使用优惠券', ...this.data.coupons.map((item) => `${item.title} - ¥${item.amount}`)],
      success: ({ tapIndex }) => {
        if (tapIndex === 0) {
          this.setData({ 'form.couponAmount': 0, selectedCouponText: '不使用优惠券' }, () => this.scheduleCalcFee())
          return
        }
        const coupon = this.data.coupons[tapIndex - 1]
        this.setData({
          'form.couponAmount': coupon.amount,
          selectedCouponText: `${coupon.title} - ¥${coupon.amount}`
        }, () => this.scheduleCalcFee())
      }
    })
  },
  async handleCalcFee() {
    const payload = this.buildFeePayload()
    const calcToken = Date.now()
    this._calcToken = calcToken
    try {
      const res = await calcFee(payload)
      if (this._calcToken !== calcToken) return
      this.updateFeeInfo(res.data || this.calcLocalFee(payload))
    } catch (error) {
      if (this._calcToken !== calcToken) return
      this.updateFeeInfo(this.calcLocalFee(payload))
    }
  },
  async handleSubmit() {
    if (!this.data.form.pickupAddress || !this.data.form.deliveryAddress) {
      showError('请先填写取件地址和送达地址')
      return
    }
    if (!this.data.form.baseFee) {
      showError('请先填写基础费用')
      return
    }
    if (this.data.form.isUrgent && !this.data.form.urgentFee) {
      showError('已开启加急，请填写加急费用')
      return
    }
    const payload = {
      ...this.data.form,
      weight: toNumber(this.data.form.weight || 1, 1),
      couponAmount: toNumber(this.data.form.couponAmount || 0, 0),
      baseFee: toNumber(this.data.form.baseFee || 0, 0),
      urgentFee: toNumber(this.data.form.urgentFee || 0, 0),
      serviceType: this.data.type,
      extra: this.data.form.pickupCode || this.data.form.goodsDesc
    }
    const res = await createOrder(this.data.type, payload)
    showSuccess('订单已创建，去完成支付')
    go(`/pages/order/pay/index?id=${res.data.id}`)
  }
})
