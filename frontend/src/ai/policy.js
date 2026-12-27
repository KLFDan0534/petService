/**
 * 通用安全策略闸门。
 *
 * 判据是「动作性质」，不是「业务名称」：
 * 本文件不出现任何页面选择器、业务实体名或专用流程，只按资金/破坏性/不可逆
 * 三类通用信号分级。换一个网站、换一个业务模块，策略同样成立。
 */

import { isFillable, labelOf, textOf } from './dom'

/** 资金相关路由：这些页面只允许读取和返回，不允许任何点击或填写。 */
export const PAY_ROUTE_PATTERN = /\/(payments?|wallets?|recharge|payment-password|refunds?|withdraw|top-?up|checkout|cashier)([/?#]|$)/i

/** 资金动作信号（按钮/链接的文字语义）。 */
const PAYMENT_PATTERN = /支付|付款|充值|提现|退款|转账|扣款|收银台|收款|购买|结算/

/** 破坏性动作信号。 */
const DESTRUCTIVE_PATTERN = /删除|移除|清空|注销|卸载|重置/

/** 对外提交 / 不可逆动作信号。 */
const IRREVERSIBLE_PATTERN = /提交|发送|发布|确认|申请|签约|授权/

/** 通用确认口令（用于 ui_confirm 的第二阶段）。 */
const CONFIRM_PATTERN = /^(?:(?:请|帮我)?(?:确认|是的|确定|执行|继续|就这样|同意)|(?:yes|confirm|go ahead|proceed))[。.!！]?$/i
const REJECT_PATTERN = /^(?:(?:不要|不|取消操作|别|保留|先不|算了)|(?:no|cancel(?: that)?|keep it))[。.!！]?$/i

/** 通用打断口令：只表示「暂停当前操作」，不含任何业务语义。 */
const ABORT_PATTERN = /^(?:(?:请|帮我)?(?:停|停止|别动|等一下|等会|先不|不要|暂停)|(?:please )?(?:stop|wait|hold on|pause))[。.!！]?$/i

export function isPayRoute(routePath) {
  return PAY_ROUTE_PATTERN.test(String(routePath || ''))
}

/**
 * 元素是否允许被 Agent 操作：返回 null 表示允许，否则返回通用拒绝理由。
 * 填写类控件只拦密码框；它们的标签/占位文字里出现资金词只是说明文字，不能误杀。
 */
export function forbidReason(el, routePath = '') {
  if (isPayRoute(routePath)) return '当前是资金相关页面，我不能帮你操作，请你自己来。'
  if (el.matches('input[type="password"]')) return '密码输入框不能由我填写。'
  if (isFillable(el)) return null
  const label = `${labelOf(el)} ${textOf(el)}`
  if (PAYMENT_PATTERN.test(label)) return '涉及资金的操作已被禁用，不能执行。'
  return null
}

/** 弹窗里是否有被禁止操作的资金/密码控件（用于给模型一句明确提示）。 */
export function dialogHasBlockedPayment(scope) {
  if (!scope) return false
  if (scope.querySelector('input[type="password"]')) return true
  return [...scope.querySelectorAll('button, a[href], [role="button"]')]
    .some((el) => PAYMENT_PATTERN.test(`${labelOf(el)} ${textOf(el)}`))
}

/**
 * 动作风险分级（完全按动作性质）：
 * - blocked：资金/密码，代码拒绝执行
 * - irreversible：对外提交/破坏性/不可逆，必须经 ui_confirm 两阶段闸门
 * - reversible：普通可逆操作，直接执行并记入撤回快照
 */
export function riskOf(action, targetLabel = '', routePath = '') {
  if (isPayRoute(routePath)) return 'blocked'
  const text = String(targetLabel || '')
  // 填写类控件只由 forbidReason 拦密码框；标签/占位文字里的资金词只是说明文字，不能误杀
  if (action === 'ui_type') return 'reversible'
  if (PAYMENT_PATTERN.test(text) || DESTRUCTIVE_PATTERN.test(text)) return 'blocked'
  if (['ui_click', 'ui_navigate', 'ui_close_dialog', 'ui_undo'].includes(action)
    && IRREVERSIBLE_PATTERN.test(text)) return 'irreversible'
  return 'reversible'
}

/** 是否用户明确确认 / 否认（用于 ui_confirm 第二阶段）。 */
export function isConfirmSpeech(text) {
  return CONFIRM_PATTERN.test(String(text || '').trim())
}
export function isRejectSpeech(text) {
  return REJECT_PATTERN.test(String(text || '').trim())
}
export function isAbortSpeech(text) {
  return ABORT_PATTERN.test(String(text || '').trim())
}

/**
 * 通用导航校验：ui_navigate 只允许静态路由，不允许从文本拼出带 ID 的路径。
 * 静态路由 = router.resolve 能命中、路径不含参数、不含纯数字 ID 段。
 * 带具体 ID 的目标必须从页面快照里真实存在的链接点击，不能由模型编造。
 */
export function navigationAllowed(raw, router) {
  const value = String(raw ?? '').trim()
  if (!value.startsWith('/')) return { ok: false, reason: '要跳转的目标需要以 / 开头的完整路径。' }
  const pathname = value.split(/[?#]/)[0]
  if (pathname.includes(':') || /\/(NaN|undefined|null)(?:\/|$)/i.test(pathname)) {
    return { ok: false, reason: '不能跳转到路由模板或无效路径，请从页面选择真实条目。' }
  }
  if (isPayRoute(pathname)) return { ok: false, reason: '资金相关页面不能进入，请你自己操作。' }
  if (/\/(?:\d+)(?:\/|$)/.test(pathname)) {
    return { ok: false, reason: '不能从文字拼出带编号的路径，请从页面快照里点击真实存在的链接。' }
  }
  let target
  try {
    target = router.resolve(value)
  } catch {
    return { ok: false, reason: `路径 ${value} 无法解析。` }
  }
  if (!target?.matched?.length) return { ok: false, reason: `路径 ${value} 没有对应的页面，请先调用 ui_navigate_pages 查看可跳转页面。` }
  if (isPayRoute(target.path || '')) return { ok: false, reason: '资金相关页面不能进入，请你自己操作。' }
  return { ok: true, target }
}
