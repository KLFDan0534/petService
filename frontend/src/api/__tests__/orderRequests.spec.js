import request from '@/utils/request'
import { getOrder, getTimeline } from '@/api/order'
import { getOrderReport } from '@/api/ai'
import { confirmBooking } from '@/api/agent'

it('订单详情与报告保留业务响应和时间线页码，预约确认只返回订单 ID', async () => {
  const sent = []
  const result = { code: 200, message: 'ok', data: 15 }
  const previous = request.defaults.adapter
  request.defaults.adapter = async config => {
    sent.push([config.method, request.getUri(config)])
    return { config, status: 200, data: result }
  }
  try {
    expect(await getOrder(15)).toEqual(result)
    expect(await getTimeline(15, { page: 2 })).toEqual(result)
    expect(await getOrderReport(15)).toEqual(result)
    expect(await confirmBooking('draft', '演示联系人', '13800000000')).toBe(15)
    expect(sent).toEqual([
      ['get', '/api/orders/15'],
      ['get', '/api/order-fulfillments/15/timeline?page=2'],
      ['get', '/api/ai/reports/order/15'],
      ['post', '/api/agent/booking/confirm'],
    ])
  } finally {
    request.defaults.adapter = previous
  }
})
