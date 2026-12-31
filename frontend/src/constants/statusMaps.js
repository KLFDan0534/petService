// 订单状态：从下单付款一路走到完成或取消
export const OrderStatus = {
  pending: { label: '待付款', badge: 'badge-warning' },
  paid: { label: '已支付', badge: 'badge-info' },
  confirmed: { label: '待接收', badge: 'badge-info' },
  received: { label: '已接收', badge: 'badge-primary' },
  in_progress: { label: '服务中', badge: 'badge-info' },
  completed: { label: '已完成', badge: 'badge-success' },
  cancelled: { label: '已取消', badge: 'badge-danger' },
  refunding: { label: '退款中', badge: 'badge-warning' },
  refunded: { label: '已退款', badge: 'badge-success' },
}

// 退款单走到哪一步了
export const RefundStatus = {
  pending: { label: '待审核', badge: 'badge-info' },
  approved: { label: '已通过(待退款)', badge: 'badge-primary' },
  rejected: { label: '已拒绝', badge: 'badge-danger' },
  completed: { label: '已完成', badge: 'badge-success' },
}

// 商家入驻的审核结果；下面两组分别是开关店模式和当前营业状态
export const MerchantStatus = {
  0: { label: '待审核', badge: 'badge-warning' },
  1: { label: '已通过', badge: 'badge-success' },
  2: { label: '已拒绝', badge: 'badge-danger' },
}

export const MerchantStoreMode = {
  0: { label: '自动', badge: 'badge-info' },
  1: { label: '开店', badge: 'badge-success' },
  2: { label: '关店', badge: 'badge-secondary' },
}

export const MerchantStoreStatus = {
  0: { label: '休息中', badge: 'badge-secondary' },
  1: { label: '营业中', badge: 'badge-success' },
}

// 看护者提交资料后的审核结果；下面一组是他此刻能不能接单
export const KeeperReviewStatus = {
  0: { label: '待审核', badge: 'badge-warning' },
  1: { label: '已通过', badge: 'badge-success' },
  2: { label: '已拒绝', badge: 'badge-danger' },
  5: { label: '已离职', badge: 'badge-secondary' },
  6: { label: '已解雇', badge: 'badge-secondary' },
}

export const KeeperOnlineStatus = {
  1: { label: '在线', badge: 'badge-success' },
  3: { label: '离线', badge: 'badge-secondary' },
  4: { label: '忙碌', badge: 'badge-warning' },
}

// 平台投诉与历史工单
export const ComplaintStatus = {
  pending: { label: '待处理', badge: 'badge-warning' },
  processing: { label: '受理中', badge: 'badge-info' },
  resolved: { label: '已处理', badge: 'badge-success' },
  rejected: { label: '已驳回', badge: 'badge-danger' },
}

export const TicketStatus = {
  pending: { label: '待处理', badge: 'badge-warning' },
  processing: { label: '处理中', badge: 'badge-info' },
  resolved: { label: '已解决', badge: 'badge-success' },
  closed: { label: '已关闭', badge: 'badge-secondary' },
}

export const TicketCategory = {
  appeal: { label: '订单申诉', badge: 'badge-warning' },
  complaint: { label: '历史工单 · 投诉', badge: 'badge-danger' },
  question: { label: '咨询', badge: 'badge-info' },
  suggestion: { label: '建议', badge: 'badge-warning' },
  other: { label: '其他', badge: 'badge-secondary' },
}

// 用户写的评价要不要过审；下面一组是追评的审核结果
export const ReviewStatus = {
  pending: { label: '待审核', badge: 'badge-warning' },
  approved: { label: '已通过', badge: 'badge-success' },
  rejected: { label: '已拒绝', badge: 'badge-danger' },
}

// 轮播图挂不挂；下面两组是实名认证进度和账号有没有被封
export const BannerStatus = {
  0: { label: '下架', badge: 'badge-secondary' },
  1: { label: '上架', badge: 'badge-success' },
}

export const RealNameStatus = {
  0: { label: '未实名', badge: 'badge-secondary' },
  1: { label: '审核中', badge: 'badge-warning' },
  2: { label: '已通过', badge: 'badge-success' },
  3: { label: '未通过', badge: 'badge-danger' },
}

export const UserStatus = {
  0: { label: '封禁', badge: 'badge-danger' },
  1: { label: '正常', badge: 'badge-success' },
}

// 一笔交易的结果
export const TransactionStatus = {
  pending: { label: '待处理', badge: 'badge-warning' },
  success: { label: '成功', badge: 'badge-success' },
  completed: { label: '已完成', badge: 'badge-success' },
  failed: { label: '失败', badge: 'badge-danger' },
}

export const PaymentStatus = {
  pending: { label: '待支付', badge: 'badge-warning' },
  success: { label: '支付成功', badge: 'badge-success' },
  failed: { label: '支付失败', badge: 'badge-danger' },
}

// 消息是哪一类，前端按这个选标签颜色
export const NotificationTypeMap = {
  system: { label: '系统', badge: 'badge-info' },
  order: { label: '订单', badge: 'badge-primary' },
  order_fulfillment: { label: '服务进度', badge: 'badge-primary' },
  care_record: { label: '照护动态', badge: 'badge-primary' },
  order_feedback: { label: '订单评价', badge: 'badge-success' },
  order_paid: { label: '新订单', badge: 'badge-primary' },
  refund: { label: '退款', badge: 'badge-warning' },
  refund_result: { label: '退款结果', badge: 'badge-warning' },
  refund_admin: { label: '退款审核', badge: 'badge-warning' },
  settlement: { label: '结算', badge: 'badge-info' },
  wallet: { label: '钱包', badge: 'badge-info' },
  coupon: { label: '优惠券', badge: 'badge-info' },
  membership: { label: '会员', badge: 'badge-info' },
  notice: { label: '公告', badge: 'badge-warning' },
  complaint: { label: '投诉', badge: 'badge-danger' },
  ticket: { label: '工单', badge: 'badge-info' },
  chat: { label: '客服', badge: 'badge-primary' },
  service_comment: { label: '评价', badge: 'badge-info' },
  review: { label: '审核结果', badge: 'badge-info' },
  report: { label: '举报', badge: 'badge-warning' },
  report_admin: { label: '举报审核', badge: 'badge-warning' },
  ai_report: { label: 'AI 报告', badge: 'badge-info' },
}

export const NotificationTypeOptions = Object.entries(NotificationTypeMap)
  .map(([value, meta]) => ({ value, label: meta.label }))

export const ReadStatus = {
  0: { label: '未读', badge: 'badge-warning' },
  1: { label: '已读', badge: 'badge-success' },
}

// 查中文文案；查不到就把原始值原样吐出来，实在没有就显示 -
export function getStatusLabel(map, key) {
  return map[key]?.label ?? (key ?? '-')
}

export function getStatusBadge(map, key) {
  return map[key]?.badge ?? 'badge-info'
}

// 文案和颜色一次拿齐，省得调用方写两遍
export function makeStatusBadge(map, key) {
  return {
    label: getStatusLabel(map, key),
    badge: getStatusBadge(map, key),
  }
}

// 直接在列表项上挂一个 label 对象，模板里就不用反复算
export function enrichWithStatus(item, statusField, statusMap, labelField = 'status_label_wsh') {
  if (!item) return item
  item[labelField] = makeStatusBadge(statusMap, item[statusField])
  return item
}
