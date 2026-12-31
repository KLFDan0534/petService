import router, { constantRoutes, merchantSupportRoutes, adminRoutes, addDynamicRoutes, resetDynamicRoutes } from '@/router'

const userRoute = (path) => constantRoutes.find((route) => route.path === path)

describe('路由角色权限', () => {
  it('客服角色可访问用户区页面', () => {
    const paths = [
      '/pets', '/merchants', '/orders', '/coupons', '/membership',
      '/payments', '/recharge', '/wallet', '/refunds', '/contacts',
      '/chat', '/favorites', '/my-reviews', '/ai', '/keeper-apply', '/customer-service/apply',
    ]
    paths.forEach((path) => {
      const route = userRoute(path)
      expect(route, path).toBeTruthy()
      expect(route.meta.roles, path).toContain('CUSTOMER_SERVICE')
    })
  })

  it('仅独立客服角色可访问客服台，不能凭客服身份进入管理后台', () => {
    expect(merchantSupportRoutes.map(route => route.path)).toEqual(['/merchant/support/chat'])
    for (const route of merchantSupportRoutes) {
      expect(route.meta.roles, route.path).toEqual(['CUSTOMER_SERVICE'])
    }
    expect(adminRoutes.every((route) => !route.meta?.roles?.includes('CUSTOMER_SERVICE'))).toBe(true)
  })

  it('商家保留门店和人员管理，客服角色增减时同步更新客服路由', () => {
    try {
      addDynamicRoutes(['ROLE_MERCHANT'])
      expect(router.hasRoute('MerchantCustomerService')).toBe(true)
      expect(router.hasRoute('MerchantOrders')).toBe(true)
      for (const route of merchantSupportRoutes) expect(router.hasRoute(route.name)).toBe(false)

      addDynamicRoutes(['MERCHANT', 'ROLE_CUSTOMER_SERVICE'])
      for (const route of merchantSupportRoutes) expect(router.hasRoute(route.name)).toBe(true)
      addDynamicRoutes(['MERCHANT'])
      for (const route of merchantSupportRoutes) expect(router.hasRoute(route.name)).toBe(false)
      expect(router.hasRoute('MerchantCustomerService')).toBe(true)
    } finally {
      resetDynamicRoutes()
    }
  })
})
