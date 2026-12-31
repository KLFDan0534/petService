import { describe, it, expect } from 'vitest'
import { resolveNotificationTarget } from '@/utils/notificationLink'

describe('notificationLink', () => {
  it('routes admin refund and report audit notifications to admin pages', () => {
    expect(resolveNotificationTarget({ type_wsh: 'refund_admin', related_id_wsh: 88 }, ['ADMIN'])).toEqual({ path: '/admin/refunds' })
    expect(resolveNotificationTarget({ type_wsh: 'report_admin', related_id_wsh: 9 }, ['ADMIN'])).toEqual({ path: '/admin/reviews' })
  })

  it('routes refund results to the refund page instead of chat', () => {
    expect(resolveNotificationTarget({ type_wsh: 'refund_result', related_id_wsh: 88 }, ['OWNER'])).toEqual({ path: '/refunds' })
    expect(resolveNotificationTarget({ type_wsh: 'refund_result', related_id_wsh: 88 }, ['MERCHANT'])).toEqual({ path: '/refunds' })
    expect(resolveNotificationTarget({ type_wsh: 'refund', related_id_wsh: 88 }, ['MERCHANT'])).toEqual({ path: '/merchant/refunds' })
    // 历史数据里退款结果被写成了 order 类型，按标题兜底到退款页
    expect(resolveNotificationTarget({
      type_wsh: 'order',
      title_wsh: '退款完成通知',
      content_wsh: '您的退款「行程有变」已完成，请登录网站查看详细信息。',
      related_id_wsh: 88,
    }, ['OWNER'])).toEqual({ path: '/refunds' })
  })

  it('routes order status, care records, and feedback to order detail', () => {
    expect(resolveNotificationTarget({ type_wsh: 'order', related_id_wsh: 20 }, ['OWNER'])).toEqual({ path: '/orders/20' })
    expect(resolveNotificationTarget({ type_wsh: 'care_record', related_id_wsh: 20 }, ['OWNER'])).toEqual({ path: '/orders/20' })
    expect(resolveNotificationTarget({ type_wsh: 'order_feedback', related_id_wsh: 20 }, ['OWNER'])).toEqual({ path: '/orders/20' })
    expect(resolveNotificationTarget({ type_wsh: 'system', title_wsh: '订单已改派', related_id_wsh: 20 }, ['KEEPER']))
      .toEqual({ path: '/orders/20' })
    // 历史照护动态通知类型是 order_fulfillment，按标题回到订单详情
    expect(resolveNotificationTarget({ type_wsh: 'order_fulfillment', title_wsh: '照护动态更新', related_id_wsh: 20 }, ['OWNER']))
      .toEqual({ path: '/orders/20' })
  })

  it('keeps order chat routing for order fulfillment messages', () => {
    expect(resolveNotificationTarget({ type_wsh: 'order_fulfillment', title_wsh: '新订单消息', related_id_wsh: 20 }, ['OWNER']))
      .toEqual({ path: '/chat', query: { orderId: '20' } })
  })

  it('订单对话通知保留发送人和订单号', () => {
    const notice = { type_wsh: 'order_fulfillment', related_id_wsh: 20, sender_id_wsh: 8 }
    const query = { orderId: '20', userId: '8' }
    expect(resolveNotificationTarget(notice, ['OWNER'])).toEqual({ path: '/chat', query })
    expect(resolveNotificationTarget(notice, ['CUSTOMER_SERVICE'])).toEqual({ path: '/merchant/support/chat', query })
  })

  it('routes merchant and member notifications to their pages', () => {
    expect(resolveNotificationTarget({ type_wsh: 'order_paid', related_id_wsh: 20 }, ['MERCHANT'])).toEqual({ path: '/merchant/orders' })
    expect(resolveNotificationTarget({ type_wsh: 'coupon', related_id_wsh: 42 }, ['OWNER'])).toEqual({ path: '/coupons' })
    expect(resolveNotificationTarget({ type_wsh: 'membership', related_id_wsh: 3 }, ['OWNER'])).toEqual({ path: '/membership' })
    expect(resolveNotificationTarget({ type_wsh: 'notice', related_id_wsh: 5 }, ['OWNER'])).toEqual({ path: '/notices/5' })
    expect(resolveNotificationTarget({ type_wsh: 'wallet' }, ['OWNER'])).toEqual({ path: '/wallet' })
    expect(resolveNotificationTarget({ type_wsh: 'ai_report', related_id_wsh: 6 }, ['OWNER'])).toEqual({ path: '/pets/6' })
  })

  it('routes complaint, ticket, and chat notifications by role', () => {
    expect(resolveNotificationTarget({ type_wsh: 'complaint', related_id_wsh: 1 }, ['OWNER'])).toEqual({ path: '/tickets', query: { complaintId: '1' } })
    expect(resolveNotificationTarget({ type_wsh: 'complaint', related_id_wsh: 1 }, ['MERCHANT']))
      .toEqual({ path: '/tickets', query: { complaintId: '1' } })
    expect(resolveNotificationTarget({ type_wsh: 'complaint', related_id_wsh: 1 }, ['CUSTOMER_SERVICE']))
      .toEqual({ path: '/tickets', query: { complaintId: '1' } })
    expect(resolveNotificationTarget({ type_wsh: 'complaint', related_id_wsh: 1 }, ['ADMIN'])).toEqual({ path: '/admin/complaints' })

    expect(resolveNotificationTarget({ type_wsh: 'ticket', related_id_wsh: 9 }, ['OWNER'])).toEqual({ path: '/tickets/9' })
    expect(resolveNotificationTarget({ type_wsh: 'ticket', related_id_wsh: 9 }, ['ROLE_MERCHANT'])).toEqual({ path: '/tickets/9' })
    expect(resolveNotificationTarget({ type_wsh: 'ticket', related_id_wsh: 9 }, ['CUSTOMER_SERVICE']))
      .toEqual({ path: '/tickets/9' })
    expect(resolveNotificationTarget({ type_wsh: 'ticket', related_id_wsh: 9 }, ['ADMIN'])).toEqual({ path: '/admin/tickets' })

    expect(resolveNotificationTarget({ type_wsh: 'chat', related_id_wsh: 3 }, ['CUSTOMER_SERVICE']))
      .toEqual({ path: '/merchant/support/chat', query: { userId: '3' } })
    expect(resolveNotificationTarget({ type_wsh: 'chat', related_id_wsh: 3 }, ['MERCHANT', 'ROLE_CUSTOMER_SERVICE']))
      .toEqual({ path: '/merchant/support/chat', query: { userId: '3' } })
    expect(resolveNotificationTarget({ type_wsh: 'chat', related_id_wsh: 3 }, ['MERCHANT']))
      .toEqual({ path: '/chat', query: { userId: '3' } })
    expect(resolveNotificationTarget({ type_wsh: 'chat', related_id_wsh: 3 }, ['OWNER']))
      .toEqual({ path: '/chat', query: { userId: '3' } })
  })

  it('keeps review and other dialog-only types on the notification page', () => {
    expect(resolveNotificationTarget({ type_wsh: 'review', related_id_wsh: 1 }, ['OWNER'])).toBeNull()
    expect(resolveNotificationTarget({ type_wsh: 'unknown_type', related_id_wsh: 1 }, ['OWNER'])).toBeNull()
    expect(resolveNotificationTarget(null, ['OWNER'])).toBeNull()
  })
})
