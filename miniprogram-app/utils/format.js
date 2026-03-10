function formatPrice(amount) {
  const num = Number(amount || 0)
  return num.toFixed(2)
}

function formatTime(value) {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const hh = String(date.getHours()).padStart(2, '0')
  const mm = String(date.getMinutes()).padStart(2, '0')
  return y + '-' + m + '-' + d + ' ' + hh + ':' + mm
}

function mapOrderStatus(status) {
  const map = {
    WAIT_PAY: '待支付',
    WAIT_ACCEPT: '待接单',
    ACCEPTED: '已接单',
    IN_PROGRESS: '进行中',
    WAIT_CONFIRM: '待确认',
    FINISHED: '已完成',
    CANCELED: '已取消',
    AFTER_SALE: '售后中',
    REFUNDED: '已退款'
  }
  return map[status] || status || '未知状态'
}

module.exports = {
  formatPrice,
  formatTime,
  mapOrderStatus
}
