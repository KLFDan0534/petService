import * as merchantService from '@/services/merchantService'

// 商家这块的算法都在这儿：星期几怎么显示，不碰数据也不发别的请求
function computeDayLabels() {
  return { 1: '周一', 2: '周二', 3: '周三', 4: '周四', 5: '周五', 6: '周六', 7: '周日' }
}

// 三个请求并行拉，回来拼成一个对象交给页面
export async function getFullProfile(id) {
  const [merchant, services, hours] = await Promise.all([
    merchantService.getById(id),
    merchantService.getServices(id),
    merchantService.getBusinessHours(id),
  ])

  return {
    merchant,
    services: services || [],
    hours: hours || [],
    dayLabels: computeDayLabels(),
    stats: {
      serviceCount: (services || []).length,
    },
    qualifications: merchant.qualifications_wsh || [],
  }
}
