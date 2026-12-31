// 通知页只做粗分类筛选，具体业务类型仍通过徽标展示。
// 新增通知类型时在这里归入大类，未知类型统一落到「其他」，不会从列表里消失。
export const NOTIFICATION_CATEGORIES = [
  { key: 'all', label: '全部' },
  { key: 'order', label: '订单与服务' },
  { key: 'interaction', label: '互动与客服' },
  { key: 'account', label: '账户与权益' },
  { key: 'platform', label: '平台与审核' },
  { key: 'other', label: '其他' },
]

const TYPE_CATEGORY = {
  order: 'order',
  order_fulfillment: 'order',
  care_record: 'order',
  order_feedback: 'order',
  order_paid: 'order',
  refund: 'order',
  refund_result: 'order',
  refund_admin: 'order',
  settlement: 'order',
  service_comment: 'order',
  ai_report: 'order',
  chat: 'interaction',
  complaint: 'interaction',
  ticket: 'interaction',
  wallet: 'account',
  coupon: 'account',
  membership: 'account',
  notice: 'platform',
  system: 'platform',
  review: 'platform',
  report: 'platform',
  report_admin: 'platform',
}

export function notificationCategoryKey(type) {
  return TYPE_CATEGORY[type] || 'other'
}
