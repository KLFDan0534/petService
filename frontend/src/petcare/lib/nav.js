/**
 * 四类角色的导航，逐字搬自 Magic Patterns 导出稿 src/shared/petcare/layouts/nav.ts。
 */
export const USER_PRIMARY = [
  { href: '/dashboard', label: '首页' },
  { href: '/services', label: '预约服务' },
  { href: '/merchants', label: '找门店' },
  { href: '/ai', label: 'AI 帮忙' },
]

export const USER_ACCOUNT = [
  {
    title: '订单与售后',
    items: [
      { href: '/refunds', label: '退款' },
    ],
  },
  {
    title: '我和它',
    items: [
      { href: '/profile', label: '我的资料' },
    ],
  },
]

export const MERCHANT_NAV = [
  {
    title: '每天看',
    items: [
      { href: '/merchant/dashboard', label: '工作台' },
      { href: '/merchant/orders', label: '订单' },
      { href: '/merchant/pets', label: '宠物' },
      { href: '/merchant/statistics', label: '数据统计' },
    ],
  },
  {
    title: '门店设置',
    items: [
      { href: '/merchant/services', label: '服务' },
      { href: '/merchant/business-hours', label: '营业时间' },
      { href: '/merchant/keepers', label: '照护师' },
      { href: '/merchant/customer-service', label: '客服人员' },
      { href: '/merchant/profile', label: '门店资料' },
    ],
  },
]

/** 路由清单里没有单独的客服布局，客服页面都在 /merchant/support/ 下。 */
export const SUPPORT_NAV = [
  { href: '/merchant/support/chat', label: '会话' },
]

export const ADMIN_NAV = [
  {
    title: '总览',
    items: [
      { href: '/admin/dashboard', label: '控制台' },
      { href: '/admin/orders', label: '订单' },
      { href: '/admin/attendance', label: '考勤' },
    ],
  },
  {
    title: '人、店、宠物',
    items: [
      { href: '/admin/users', label: '用户' },
      { href: '/admin/merchants', label: '商家' },
      { href: '/admin/keepers', label: '照护师' },
      { href: '/admin/pets', label: '宠物' },
      { href: '/admin/real-name-reviews', label: '实名审核' },
      { href: '/admin/qualifications', label: '资质审核' },
    ],
  },
  {
    title: '资金',
    items: [
      { href: '/admin/payments', label: '支付' },
      { href: '/admin/refunds', label: '退款' },
      { href: '/admin/transactions', label: '交易流水' },
      { href: '/admin/wallets', label: '钱包' },
    ],
  },
  {
    title: '会员与优惠',
    items: [
      { href: '/admin/coupons', label: '优惠券' },
      { href: '/admin/member-plans', label: '会员套餐' },
      { href: '/admin/membership-users', label: '会员用户' },
    ],
  },
  {
    title: '售后与内容',
    items: [
      { href: '/admin/tickets', label: '历史工单' },
      { href: '/admin/complaints', label: '投诉管理' },
      { href: '/admin/reviews', label: '评价审核' },
      { href: '/admin/notices', label: '公告' },
      { href: '/admin/notifications', label: '通知' },
      { href: '/admin/banners', label: '广告图' },
    ],
  },
  {
    title: '系统',
    items: [
      { href: '/admin/service-categories', label: '服务分类' },
      { href: '/admin/categories', label: '分类' },
      { href: '/admin/roles', label: '角色权限' },
      { href: '/admin/files', label: '文件' },
      { href: '/admin/operation-logs', label: '操作日志' },
    ],
  },
]

/** 当前页对应哪一项：取匹配得最长的那个，详情页会落在它的列表上。 */
export function activeHref(items, path) {
  const clean = String(path || '').split('?')[0]
  return items
    .filter(({ href }) => clean === href || clean.startsWith(`${href}/`))
    .sort((a, b) => b.href.length - a.href.length)[0]?.href
}

/** 不在导航里的页面：叫什么、上级是谁。:id 代表任意编号。 */
const SUB_PAGES = {
  '/ai/chat': { label: 'AI 问答', parent: '/ai' },
  '/ai/agent': { label: 'AI 代办', parent: '/ai' },
  '/services/:id': { label: '服务详情', parent: '/services' },
  '/merchants/:id': { label: '门店详情', parent: '/merchants' },
  '/keepers/:id': { label: '照护师主页', parent: '/merchants' },
  '/orders/:id': { label: '订单详情', parent: '/orders' },
  '/tickets/:id': { label: '工单详情', parent: '/tickets' },
  '/pets/:id': { label: '宠物档案', parent: '/pets' },
  '/notices/:id': { label: '公告详情', parent: '/dashboard' },
  '/my-reviews': { label: '我的评价', parent: '/orders' },
  '/profile/account': { label: '账号与安全', parent: '/profile' },
  '/profile/identity': { label: '实名认证', parent: '/profile' },
  '/profile/real-name': { label: '填写实名信息', parent: '/profile/identity' },
  '/profile/:id': { label: '修改账号信息', parent: '/profile/account' },
  '/login': { label: '登录', parent: '/dashboard' },
  '/register': { label: '注册', parent: '/login' },
  '/forget-password': { label: '忘记密码', parent: '/login' },
}

/** 收在名字下面的页面，上级默认是首页；这几页有更近的上级。 */
const ACCOUNT_PARENTS = {
  '/refunds': '/orders',
  '/complaints': '/orders',
  '/tickets': '/orders',
  '/recharge': '/wallet',
  '/payments': '/wallet',
  '/favorites': '/profile',
  '/keeper-apply': '/profile',
}

export const pathOf = (href) => String(href || '').split('?')[0]
const subPage = (path) => SUB_PAGES[path] ?? SUB_PAGES[path.replace(/\/[^/]+$/, '/:id')]

const STAFF_HOME = /^\/(admin|merchant\/support|merchant)\//

/** 后台三端：带着筛选条件点进来的列表，和收在“门店设置”里的页面，上级是工作台。 */
function staffParent(href, area) {
  const path = pathOf(href)
  const home = `${area}dashboard`
  if (path === home || path === '/merchant/support/chat') return undefined
  const setting = MERCHANT_NAV[1].items.some((item) => item.href === path)
  return setting || href.includes('?') ? home : undefined
}

/** 直接打开这一页时，返回去哪里；一级导航页没有上级。 */
export function parentOf(href) {
  const path = pathOf(href)
  const area = STAFF_HOME.exec(path)?.[0]
  if (area) return staffParent(href, area)
  if (flatten(USER_ACCOUNT).some((item) => item.href === path)) return ACCOUNT_PARENTS[path] ?? '/dashboard'
  if (/^\/\d{3}$/.test(path)) return '/dashboard'
  return subPage(path)?.parent
}

/** 返回按钮用来说明去处的名称 */
export function labelOf(href) {
  const path = pathOf(href)
  const items = [...USER_PRIMARY, ...flatten(USER_ACCOUNT), ...flatten(MERCHANT_NAV), ...SUPPORT_NAV, ...flatten(ADMIN_NAV)]
  return items.find((item) => item.href === path)?.label ?? subPage(path)?.label ?? '上一页'
}

export const flatten = (groups) => groups.flatMap((group) => group.items)

/** 去掉当前账号没有权限的项，空组一并去掉。 */
export function allowed(groups, roles) {
  const list = Array.isArray(roles) ? roles : []
  return groups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => (
        (!item.roles || item.roles.some((role) => list.includes(role)))
        && (!item.hideFor || !item.hideFor.some((role) => list.includes(role)))
      )),
    }))
    .filter((group) => group.items.length > 0)
}
