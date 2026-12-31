// 通知点击后的目标页面：先按通知类型判断业务语义，再结合当前用户角色选择对应端的页面。
// 只有真正需要看详情的通知才返回 null，由通知页弹窗展示标题和正文。

function normalizeRoles(roles) {
  const list = Array.isArray(roles) ? roles : []
  return new Set(list.map((role) => String(role).replace(/^ROLE_/, '')))
}

function isLegacyRefundNotification(notification) {
  return notification.type_wsh === 'order'
    && `${notification.title_wsh || ''}${notification.content_wsh || ''}`.includes('退款')
}

function isLegacyCareRecordNotification(notification) {
  return notification.type_wsh === 'order_fulfillment'
    && String(notification.title_wsh || '').includes('照护动态')
}

function isLegacyReassignNotification(notification) {
  return notification.type_wsh === 'system'
    && String(notification.title_wsh || '').includes('订单已改派')
}

export function resolveNotificationTarget(notification, roles = []) {
  if (!notification) return null

  const roleSet = normalizeRoles(roles)
  const isAdmin = roleSet.has('ADMIN')
  const isMerchant = roleSet.has('MERCHANT')
  const isCustomerService = roleSet.has('CUSTOMER_SERVICE')
  const relatedId = Number(notification.related_id_wsh)
  const hasRelatedId = Number.isFinite(relatedId) && relatedId > 0

  // 兼容历史通知：旧版本把退款结果、照护动态、改派通知写进了 order/order_fulfillment/system。
  if (isLegacyRefundNotification(notification)) return { path: '/refunds' }
  if (isLegacyCareRecordNotification(notification)) {
    return hasRelatedId ? { path: `/orders/${relatedId}` } : null
  }
  if (isLegacyReassignNotification(notification)) {
    return hasRelatedId ? { path: `/orders/${relatedId}` } : null
  }

  switch (notification.type_wsh) {
    // 订单状态、照护动态、评价与结算：都回到订单详情
    case 'order':
    case 'care_record':
    case 'order_feedback':
      return hasRelatedId ? { path: `/orders/${relatedId}` } : null

    // 订单聊天消息才进入订单对话
    case 'order_fulfillment': {
      if (!hasRelatedId) return null
      const query = { orderId: String(relatedId) }
      if (notification.sender_id_wsh) query.userId = String(notification.sender_id_wsh)
      return { path: isCustomerService && query.userId ? '/merchant/support/chat' : '/chat', query }
    }

    // 用户退款结果去退款申请页；商家退款处理通知去商家退款页
    case 'refund_result':
      return { path: '/refunds' }
    case 'refund':
      return { path: isMerchant || isAdmin ? '/merchant/refunds' : '/refunds' }
    case 'refund_admin':
      return { path: '/admin/refunds' }

    // 商家经营与用户权益
    case 'order_paid':
      return { path: '/merchant/orders' }
    case 'settlement':
    case 'service_comment':
      return null
    case 'wallet':
      return roleSet.has('OWNER') || roleSet.has('KEEPER') || isMerchant || isAdmin
        ? { path: '/wallet' }
        : null
    case 'coupon':
      return { path: '/coupons' }
    case 'membership':
      return { path: '/membership' }

    // 公告与审核
    case 'notice':
      return hasRelatedId ? { path: `/notices/${relatedId}` } : null
    case 'report_admin':
      return { path: '/admin/reviews' }
    case 'report':
    case 'review':
    case 'system':
      return null

    // 仅客服进入客服台，其他身份进入个人会话。
    case 'chat':
      if (isCustomerService) {
        return hasRelatedId
          ? { path: '/merchant/support/chat', query: { userId: String(relatedId) } }
          : { path: '/merchant/support/chat' }
      }
      return hasRelatedId
        ? { path: '/chat', query: { userId: String(relatedId) } }
        : { path: '/chat' }
    case 'complaint':
      if (isAdmin) return { path: '/admin/complaints' }
      return hasRelatedId ? { path: '/tickets', query: { complaintId: String(relatedId) } } : { path: '/tickets' }
    case 'ticket':
      if (isAdmin) return { path: '/admin/tickets' }
      return hasRelatedId ? { path: `/tickets/${relatedId}` } : { path: '/tickets' }

    case 'ai_report':
      return hasRelatedId ? { path: `/pets/${relatedId}` } : null
    default:
      return null
  }
}
