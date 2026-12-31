import { describe, it, expect } from 'vitest'
import {
  NOTIFICATION_CATEGORIES,
  notificationCategoryKey,
} from '@/utils/notificationCategory'

describe('notificationCategory', () => {
  it('groups business types into coarse categories', () => {
    for (const type of ['order', 'order_fulfillment', 'care_record', 'order_feedback', 'order_paid',
      'refund', 'refund_result', 'refund_admin', 'settlement', 'service_comment', 'ai_report']) {
      expect(notificationCategoryKey(type)).toBe('order')
    }
    for (const type of ['chat', 'complaint', 'ticket']) {
      expect(notificationCategoryKey(type)).toBe('interaction')
    }
    for (const type of ['wallet', 'coupon', 'membership']) {
      expect(notificationCategoryKey(type)).toBe('account')
    }
    for (const type of ['notice', 'system', 'review', 'report', 'report_admin']) {
      expect(notificationCategoryKey(type)).toBe('platform')
    }
  })

  it('falls back to other for unknown types', () => {
    expect(notificationCategoryKey('new_business_type')).toBe('other')
    expect(notificationCategoryKey(null)).toBe('other')
  })

  it('exposes the coarse tab labels', () => {
    expect(NOTIFICATION_CATEGORIES.map((item) => item.label))
      .toEqual(['全部', '订单与服务', '互动与客服', '账户与权益', '平台与审核', '其他'])
  })
})
