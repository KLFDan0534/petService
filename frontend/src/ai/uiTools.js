/**
 * 语音操作助手的界面工具：读当前界面元素、伪点击、填输入框、撤回。
 *
 * 第一性原理：AI 操作界面 = 读 DOM + 派发原生事件。本文件不依赖任何页面组件的配合，
 * 靠浏览器标准 API 完成；所有写操作都在浏览器内执行，后端拿不到也改不了任何业务数据。
 *
 * 安全兜底全部在代码层（不依赖提示词）：
 * 1. 采集清单时就把支付/提现/退款/充值/密码类元素剔除，模型看不到它们；
 * 2. 执行点击、输入前再用 forbidReason() 校验一次，模型编造文字也点不到；
 * 3. 资金相关路由下（/payments、/wallet、/recharge、/profile/payment-password、/refunds…）直接拒绝操作；
 * 4. 文本框里的用户内容（value）不回传给模型，也不参与支付词判定，避免"备注里写了支付"导致输入框失联；
 * 5. 关闭弹窗的兜底按钮只认"关闭 / 取消 / 返回 / 收起 / ×"这几个整词，绝不拿"确认取消订单"去模糊匹配。
 */

/** 可交互元素选择器（项目无 UI 框架，@click 都落在 button/a 或带 role 的节点上）。 */
const INTERACTIVE_SELECTOR = [
  'button',
  'a[href]',
  'input:not([type="hidden"])',
  'select',
  'textarea',
  '[role="button"]',
  '[role="tab"]',
  '[role="option"]',
  '[role="menuitem"]',
  '[role="link"]',
  '[role="checkbox"]',
  '[role="radio"]',
  '[role="switch"]',
].join(',')

/** 能带"选中态"的控件：点一下会切换筛选/排序/标签页的按钮。 */
const ACTIVE_SELECTOR = 'button, [role="button"], [role="tab"], [role="radio"], [role="checkbox"], [role="switch"], [role="option"]'

/** 资金类文案：命中的元素一律不允许 AI 触碰或填写。 */
const PAYMENT_PATTERN = /支付|付款|充值|提现|收银台|退款/

/** 资金相关路由：在这些页面 AI 只能读，不能点、不能填。 */
const PAY_ROUTE_PATTERN = /\/(payments?|wallets?|recharge|payment-password|refunds?|withdraw|top-?up)(\/|$)/

/** 一次最多告诉模型多少个元素，避免清单过长拖慢语音回合。 */
const MAX_ELEMENTS = 120

/** 弹窗兜底关闭按钮的整词文案（精确相等，不做包含匹配）。 */
const DIALOG_CLOSE_WORDS = new Set(['关闭', '取消', '返回', '收起', '×', '✕', '✖'])

/** 选中态类名约定（项目分类/排序按钮用 class="active"，同时兼容 aria 状态）。 */
const ACTIVE_CLASS_PATTERN = /(^|\s)(active|is-active|selected|is-selected)(\s|$)/

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function normalize(text) {
  return String(text ?? '').replace(/\s+/g, '').toLowerCase()
}

/** 渲染文本：浏览器用 innerText，jsdom（无 innerText）退回 textContent。 */
function textOf(el) {
  const raw = typeof el.innerText === 'string' ? el.innerText : el.textContent
  return String(raw ?? '').replace(/\s+/g, ' ').trim()
}

/**
 * 元素的各个可读文本（去重、去空），来源优先级：aria-label / title / label 关联 / placeholder / name。
 * 不含 text 输入框里的 value（用户内容不回传模型）；只有 submit/button 型 input 的 value 才是按钮文字。
 */
function labelParts(el) {
  const parts = []
  const push = (text) => {
    const value = String(text ?? '').replace(/\s+/g, ' ').trim()
    if (value && !parts.some((item) => item.toLowerCase() === value.toLowerCase())) parts.push(value)
  }
  push(el.getAttribute('aria-label'))
  push(el.getAttribute('title'))
  if (el.labels && el.labels.length) {
    for (const label of el.labels) push(label.textContent)
  } else if (el.id) {
    for (const label of document.querySelectorAll('label[for]')) {
      if (label.htmlFor === el.id) push(label.textContent)
    }
  }
  push(el.getAttribute('placeholder'))
  push(el.getAttribute('name'))
  if (el.matches('input[type="submit"], input[type="button"]')) push(el.value)
  push(textOf(el))
  return parts
}

/** 给模型看的名称（截断到 40 字）。 */
function labelOf(el) {
  return labelParts(el).join(' ').slice(0, 40)
}

function tagOf(el) {
  const tag = el.tagName.toLowerCase()
  if (tag === 'input' && el.type && el.type !== 'text') return `input[${el.type}]`
  return tag
}

function isVisible(el) {
  const rect = el.getBoundingClientRect()
  if (rect.width <= 0 || rect.height <= 0) return false
  const style = getComputedStyle(el)
  return style.display !== 'none' && style.visibility !== 'hidden' && style.opacity !== '0'
}

/** 能否被 AI 操作：返回 null 表示允许，否则返回拒绝理由。 */
function forbidReason(el) {
  if (el.matches('input[type="password"]')) return '密码输入框不能由我填写。'
  if (PAYMENT_PATTERN.test(labelParts(el).join(' '))) return '支付、付款、充值等资金相关操作已被禁用，不能执行。'
  return null
}

/** 元素是否处于选中态（筛选/排序/标签页）。 */
function isActive(el) {
  return el.getAttribute('aria-pressed') === 'true'
    || el.getAttribute('aria-selected') === 'true'
    || el.getAttribute('aria-current') === 'true'
    || el.getAttribute('aria-checked') === 'true'
    || (typeof el.className === 'string' && ACTIVE_CLASS_PATTERN.test(el.className))
}

/**
 * 元素所在卡片/列表项的标题，帮模型区分"第二个服务""哪个套餐"这类说法。
 * role="radio" 是会员套餐卡（套餐名在 h3 里），也要能取到标题。
 */
function contextOf(el) {
  const holder = el.closest('article, li, tr, [role="listitem"], [role="radio"]')
  if (!holder) return ''
  const heading = holder.querySelector('h1, h2, h3, h4, h5')
  return heading ? heading.textContent.replace(/\s+/g, ' ').trim().slice(0, 16) : ''
}

function positionOf(el) {
  const rect = el.getBoundingClientRect()
  const x = Math.round(((rect.left + rect.width / 2) / (window.innerWidth || 1)) * 100)
  const y = Math.round(((rect.top + rect.height / 2) / (window.innerHeight || 1)) * 100)
  return `${Math.min(100, Math.max(0, x))}%,${Math.min(100, Math.max(0, y))}%`
}

/** 元素是否整个在当前视口之外：返回 "上" / "下" / ""。 */
function offscreenOf(el) {
  const rect = el.getBoundingClientRect()
  const height = window.innerHeight || 0
  if (!height) return ''
  if (rect.top >= height) return '下'
  if (rect.bottom <= 0) return '上'
  return ''
}

/** 页面里可滚动的容器：弹窗打开时优先滚弹窗内容区，否则滚整个页面。 */
function scrollTarget(dialog) {
  if (dialog) {
    const scroller = [dialog, ...dialog.querySelectorAll('*')].find((el) => {
      if (el.scrollHeight <= el.clientHeight + 4) return false
      const overflowY = getComputedStyle(el).overflowY
      return overflowY === 'auto' || overflowY === 'scroll' || overflowY === 'overlay'
    })
    if (scroller) return { el: scroller, isWindow: false, inDialog: true }
  }
  return { el: document.scrollingElement || document.documentElement, isWindow: true, inDialog: false }
}

function readScroll(dialog) {
  const target = scrollTarget(dialog)
  const { el, isWindow } = target
  const viewport = isWindow ? (window.innerHeight || 0) : el.clientHeight
  const max = Math.max(0, (el.scrollHeight || 0) - viewport)
  const top = isWindow ? (window.scrollY ?? el.scrollTop ?? 0) : (el.scrollTop || 0)
  return { ...target, top, max, viewport }
}

/** 执行滚动：优先用平滑滚动；jsdom 或老浏览器没有 scrollTo 时退回直接设 scrollTop。 */
function applyScroll(target, top) {
  const options = { top, behavior: 'smooth' }
  if (target.isWindow) {
    if (typeof window.scrollTo === 'function') {
      try {
        window.scrollTo(options)
        return
      } catch {
        /* 退回 scrollTop */
      }
    }
    const root = document.scrollingElement || document.documentElement
    root.scrollTop = top
  } else {
    if (typeof target.el.scrollTo === 'function') {
      try {
        target.el.scrollTo(options)
        return
      } catch {
        /* 退回 scrollTop */
      }
    }
    target.el.scrollTop = top
  }
}

/** 弹窗里是否有被禁止操作的支付/密码控件（用于给模型一句明确提示）。 */
function dialogHasBlockedPayment(scope) {
  if (!scope) return false
  if (scope.querySelector('input[type="password"]')) return true
  return [...scope.querySelectorAll('button, a[href], [role="button"]')].some((el) => PAYMENT_PATTERN.test(labelParts(el).join(' ')))
}

/**
 * 创建界面工具集。
 * @param {{ currentRoute: { value: { path: string, fullPath: string } }, push: Function, back: Function }} router vue-router 实例
 */
export function createUiTools(router) {
  /** 短编号（e1、e2…）→ DOM 元素；编号单调递增且绝不复用，页面变了旧编号不会"撞"到新元素。 */
  const refs = new Map()
  let refSeq = 0
  /** 撤回快照栈：每次 AI 改动界面前拍一张（最多 10 张）。 */
  const snapshots = []

  function isPayRoute() {
    return PAY_ROUTE_PATTERN.test(router.currentRoute.value.path || '')
  }

  // ───────────────────────── 弹窗 ─────────────────────────

  function dialogs() {
    return [...document.querySelectorAll('[role="dialog"], [aria-modal="true"]')]
      .filter((el) => isVisible(el) && !el.closest('[data-ai-ignore]'))
  }

  /** 最上层弹窗；有弹窗时界面只允许操作弹窗内的元素（底层元素被遮罩挡住）。 */
  function dialogScope() {
    const list = dialogs()
    return list.length ? list[list.length - 1] : null
  }

  /**
   * 弹窗的关闭按钮：显式按钮优先；兜底只接受"整词"文案，避免把「确认取消订单」误当关闭按钮。
   */
  function dialogCloseButton(dialog) {
    const explicit = dialog.querySelector('button[aria-label="关闭"]') || dialog.querySelector('.app-dialog__close')
    if (explicit) return explicit
    return [...dialog.querySelectorAll('button')].find((btn) => {
      const text = textOf(btn).replace(/\s+/g, '')
      return DIALOG_CLOSE_WORDS.has(text)
    }) || null
  }

  // ───────────────────────── 采集 ─────────────────────────

  /**
   * 重新采集当前界面：未变化的元素沿用原编号（元素上 data-ai-ref 仍在且仍指向该节点），
   * 新出现的元素才分配新编号；旧编号绝不复用给别的元素。
   */
  function collect() {
    const next = new Map()
    const scope = dialogScope()
    for (const el of document.querySelectorAll(INTERACTIVE_SELECTOR)) {
      if (next.size >= MAX_ELEMENTS) break
      if (scope && !scope.contains(el)) continue
      if (el.closest('[data-ai-ignore]')) continue
      if (!isVisible(el)) continue
      if (forbidReason(el)) continue
      let id = el.getAttribute('data-ai-ref')
      if (!id || refs.get(id) !== el) {
        id = `e${++refSeq}`
        el.setAttribute('data-ai-ref', id)
      }
      next.set(id, el)
    }
    // 这次没采集到的旧元素（不可见 / 被剔除 / 已脱离文档）：清掉它身上的编号属性
    for (const [id, el] of refs) {
      if (!next.has(id) && el.getAttribute('data-ai-ref') === id) el.removeAttribute('data-ai-ref')
    }
    refs.clear()
    for (const [id, el] of next) refs.set(id, el)
  }

  function listElements() {
    collect()
    const route = router.currentRoute.value
    const scope = dialogScope()
    const notes = []
    if (scope) notes.push('当前有弹窗，只列出弹窗内元素')
    if (scope && dialogHasBlockedPayment(scope)) notes.push('弹窗里有支付/密码控件，已被禁止由我操作，需要用户自己输入支付密码完成支付')
    if (isPayRoute()) notes.push('资金相关页面不提供操作，只能返回')
    {
      const scroll = readScroll(scope)
      if (scroll.max > 0 && scroll.max - scroll.top > 8) {
        if (scroll.inDialog) notes.push('弹窗内容可滚动，可调用 ui_scroll 向下查看')
        else if (!scope) notes.push('当前页面下方还有内容，可调用 ui_scroll 向下查看')
      }
    }
    const suffix = notes.length ? `（${notes.join('；')}）` : ''
    if (!refs.size) return `当前页面：${route.path}。界面上没有可交互元素${suffix}。`
    const lines = []
    for (const [id, el] of refs) {
      const parts = [`[${id}]`, tagOf(el), `"${labelOf(el)}"`]
      const ctx = contextOf(el)
      if (ctx) parts.push(`ctx=${ctx}`)
      parts.push(`pos=${positionOf(el)}`)
      const offscreen = offscreenOf(el)
      if (offscreen) parts.push(`屏外(${offscreen})`)
      if (el.disabled || el.getAttribute('aria-disabled') === 'true') parts.push('不可用')
      if (el.checked) parts.push('已勾选')
      lines.push(parts.join(' '))
    }
    return `当前页面：${route.path}${suffix}，共 ${refs.size} 个可交互元素，按从上到下、从左到右排列：\n${lines.join('\n')}`
  }

  /**
   * 滚动页面（或弹窗内容区）。
   * args: { direction: 'down'|'up'|'top'|'bottom'（默认 down）, text?: 把文字包含该内容的元素滚到屏幕中间 }
   */
  async function scroll(args) {
    const text = args.text == null ? '' : String(args.text).trim()
    if (text) {
      collect()
      const hit = candidates(text)[0]
      if (!hit) {
        return `界面上没有找到文字包含「${text}」的元素${isPayRoute() ? '（资金相关页面不提供操作）' : '，请先重新读取界面清单'}。`
      }
      hit.el.scrollIntoView?.({ block: 'center', behavior: 'smooth' })
      await sleep(450)
      return `已把「${labelOf(hit.el)}」滚动到屏幕中间。`
    }

    const raw = args.direction == null ? 'down' : String(args.direction).trim().toLowerCase()
    const direction = ['down', 'up', 'top', 'bottom'].includes(raw) ? raw : 'down'
    const before = readScroll(dialogScope())
    if (dialogScope() && !before.inDialog) return '弹窗内容不需要滚动。'
    if (before.max <= 0) return '当前页面没有可滚动的内容。'

    const step = Math.max(200, Math.round((before.viewport || 600) * 0.75))
    let goal
    if (direction === 'down') goal = Math.min(before.max, before.top + step)
    else if (direction === 'up') goal = Math.max(0, before.top - step)
    else if (direction === 'top') goal = 0
    else goal = before.max

    if (Math.abs(goal - before.top) <= 2) {
      if (direction === 'down' || direction === 'bottom') return '已经到页面底部了，没有更多内容。'
      return '已经到页面顶部了。'
    }
    applyScroll(before, goal)
    await sleep(450)
    const after = readScroll(dialogScope())
    const percent = Math.round((after.top / after.max) * 100)
    const atBottom = after.max - after.top <= 8
    if (direction === 'top') return '已回到页面顶部。'
    if (direction === 'bottom') return '已滚动到页面底部。'
    if (direction === 'up') return `已向上滚动，当前显示页面约 ${percent}%。`
    return `已向下滚动，当前显示页面约 ${percent}%${atBottom ? '，已到页面底部' : '，下方还有内容'}。`
  }

  // ───────────────────────── 定位 ─────────────────────────

  /** 按文字找候选元素：完全匹配优先，其次包含匹配；保持 DOM 顺序；只认仍在文档中且可见的元素。 */
  function candidates(text) {
    const q = normalize(text)
    if (!q) return []
    const scope = dialogScope()
    const exact = []
    const partial = []
    for (const [id, el] of refs) {
      if (!el.isConnected || !isVisible(el)) continue
      // 弹窗打开时底层元素被遮罩挡住，不能按文字匹配到
      if (scope && !scope.contains(el)) continue
      const label = normalize(labelParts(el).join(' '))
      if (!label) continue
      if (label === q) exact.push({ id, el })
      else if (label.includes(q)) partial.push({ id, el })
    }
    return exact.length ? exact : partial
  }

  /** 在页面里按完整标签文字 + 第几个找可切换状态的控件。 */
  function findByLabel(text, nth) {
    const q = normalize(text)
    if (!q) return null
    const matches = [...document.querySelectorAll(ACTIVE_SELECTOR)]
      .filter((el) => !el.closest('[data-ai-ignore]') && isVisible(el) && normalize(labelParts(el).join(' ')) === q)
    return matches[nth - 1] || null
  }

  /**
   * 定位目标元素。
   * - 传了 id：直接查清单；元素仍在文档、可见、位于当前弹窗作用域内才算命中；失效就报"编号已过期"。
   * - 传了 text：按**当前界面重新采集**后的 DOM 顺序取第 nth 个。
   *   不能拿旧清单算 nth：列表重渲染后旧清单会漏掉新出现的同名按钮（比如筛选撤回后新建的卡片），
   *   只剩被复用的少数几个，"第 2 个"就会错位点到别的服务上。
   */
  function resolve(args) {
    const id = args.id == null ? '' : String(args.id).trim()
    const text = args.text == null ? '' : String(args.text).trim()

    if (id) {
      if (!refs.size) collect()
      const el = refs.get(id)
      const scope = dialogScope()
      if (el && el.isConnected && isVisible(el) && (!scope || scope.contains(el))) {
        return { el, label: labelOf(el) }
      }
      if (!text) {
        collect()
        return { error: '元素编号已过期（页面变化过），请重新读取界面清单。' }
      }
    }
    if (!text) return { error: '需要提供元素文字 text 或清单编号 id。' }

    collect()
    const nth = Math.max(1, parseInt(args.nth, 10) || 1)
    const list = candidates(text)
    if (!list.length) {
      return { error: `界面上没有找到文字包含「${text}」的元素${isPayRoute() ? '（资金相关页面不提供操作）' : '，请先重新读取界面清单'}。` }
    }
    if (nth > list.length) return { error: `文字包含「${text}」的元素只有 ${list.length} 个，没有第 ${nth} 个。` }
    const hit = list[nth - 1]
    return { el: hit.el, id: hit.id, nth, label: labelOf(hit.el) }
  }

  // ───────────────────────── 快照与撤回 ─────────────────────────

  function formFields() {
    return [...document.querySelectorAll('input:not([type="hidden"]):not([type="password"]), select, textarea')]
      .filter((el) => !el.closest('[data-ai-ignore]'))
  }

  function readFields() {
    return formFields().map((el) =>
      el.type === 'checkbox' || el.type === 'radio' ? { checked: el.checked } : { value: el.value })
  }

  /** 字段数量一致才恢复；返回是否执行了恢复（数量不一致时不动，避免把值填到别的输入框）。 */
  function restoreFields(fields) {
    const els = formFields()
    if (els.length !== fields.length) return false
    fields.forEach((field, index) => {
      const el = els[index]
      if ('checked' in field) {
        el.checked = field.checked
        el.dispatchEvent(new Event('change', { bubbles: true }))
      } else if (el.value !== field.value) {
        el.value = field.value
        el.dispatchEvent(new Event('input', { bubbles: true }))
        el.dispatchEvent(new Event('change', { bubbles: true }))
      }
    })
    return true
  }

  /** 记录当前处于选中态的按钮（分类/排序/标签页），撤回时据此点回。 */
  function activeControls() {
    const list = []
    const seen = new Map()
    for (const el of document.querySelectorAll(ACTIVE_SELECTOR)) {
      if (!isVisible(el) || el.closest('[data-ai-ignore]')) continue
      if (!isActive(el)) continue
      const text = labelParts(el).join(' ')
      const key = normalize(text)
      const nth = (seen.get(key) || 0) + 1
      seen.set(key, nth)
      list.push({ text, nth })
    }
    return list
  }

  /** 把被切走的选中态点回来（单选类筛选/排序可以还原；多选组可能只还原一部分）。 */
  function restoreActive(activeList) {
    let restored = 0
    for (const item of activeList) {
      const el = findByLabel(item.text, item.nth)
      if (el && !isActive(el) && !el.disabled && !forbidReason(el)) {
        el.click()
        restored += 1
      }
    }
    return restored
  }

  function snapshot() {
    const route = router.currentRoute.value
    snapshots.push({
      fullPath: route.fullPath || route.path,
      hadDialog: dialogs().length > 0,
      fields: readFields(),
      active: activeControls(),
    })
    if (snapshots.length > 10) snapshots.shift()
  }

  // ───────────────────────── 动作 ─────────────────────────

  async function click(args) {
    if (isPayRoute()) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    const target = resolve(args)
    if (target.error) return target.error
    const reason = forbidReason(target.el)
    if (reason) return reason
    if (target.el.disabled) return `「${target.label}」当前不可用（可能还有必填项没填）。`
    snapshot()
    target.el.scrollIntoView?.({ block: 'center' })
    target.el.focus?.()
    target.el.click()
    await sleep(300)
    return target.nth && target.nth > 1 ? `已点击第 ${target.nth} 个「${target.label}」。` : `已点击「${target.label}」。`
  }

  async function type(args) {
    if (isPayRoute()) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    const value = args.value == null ? '' : String(args.value)
    const target = resolve(args)
    if (target.error) return target.error
    const el = target.el
    const reason = forbidReason(el)
    if (reason) return reason
    if (el.disabled || el.readOnly) return `「${target.label}」当前不能输入。`
    const tag = el.tagName
    if (tag !== 'INPUT' && tag !== 'TEXTAREA' && tag !== 'SELECT') return `「${target.label}」不是输入框，没法填写。`
    if (el.matches('input[type="checkbox"], input[type="radio"]')) return `「${target.label}」是勾选项，请用“点击”来切换。`

    if (tag === 'SELECT') {
      const option = [...el.options].find((item) =>
        item.value === value || normalize(item.textContent) === normalize(value))
        || [...el.options].find((item) => normalize(item.textContent).includes(normalize(value)))
      if (!option) return `下拉框「${target.label}」里没有「${value}」这个选项。`
      snapshot()
      el.value = option.value
      el.dispatchEvent(new Event('change', { bubbles: true }))
    } else {
      snapshot()
      // 用原型上的 value setter 赋值，再派发 input/change，Vue 的 v-model 才会更新
      const proto = tag === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype
      const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set
      el.focus?.()
      if (setter) setter.call(el, value)
      else el.value = value
      el.dispatchEvent(new Event('input', { bubbles: true }))
      el.dispatchEvent(new Event('change', { bubbles: true }))
      el.dispatchEvent(new Event('blur', { bubbles: true }))
      el.blur?.()
    }
    await sleep(150)
    return `已在「${target.label}」填入「${value.slice(0, 30)}」。`
  }

  async function back() {
    const state = window.history.state
    if (!state || !state.back) return '现在已经是第一个页面，没有上一页。'
    snapshot()
    router.back()
    await sleep(320)
    return '已返回上一页。'
  }

  async function closeDialog() {
    const list = dialogs()
    if (!list.length) return '当前没有打开的弹窗。'
    const button = dialogCloseButton(list[list.length - 1])
    if (!button) return '这个弹窗没有单独的关闭按钮，需要你手动选一下。'
    snapshot()
    button.click()
    await sleep(200)
    return '已关闭弹窗。'
  }

  async function undo() {
    const snap = snapshots.pop()
    if (!snap) return '没有可以撤回的操作。'
    const notes = []
    let changed = false

    // 1) AI 操作前没弹窗、操作后开着 → 关掉（关不掉就留着，如实汇报）
    if (!snap.hadDialog) {
      const button = [...dialogs()].reverse().map(dialogCloseButton).find(Boolean)
      if (button) {
        button.click()
        await sleep(180)
        notes.push('弹窗')
        changed = true
      }
    }

    // 2) 路由：回到了别的页面就导航回去；导航失败（守卫拦截/参数失效）就到此为止，不在错页乱恢复字段
    const here = router.currentRoute.value.fullPath || router.currentRoute.value.path
    if (here !== snap.fullPath) {
      let failure
      try {
        failure = await router.push(snap.fullPath)
      } catch {
        failure = true
      }
      if (failure) return '页面已变化，无法撤回上一步操作。'
      await sleep(240)
      notes.push('页面')
      changed = true
    }

    // 3) 被切走的选中态（分类/排序等）：把快照里当时选中的按钮点回来
    const restoredActive = restoreActive(snap.active)
    if (restoredActive) {
      notes.push('筛选')
      changed = true
      await sleep(120)
    }

    // 4) 输入框：字段数量一致才按顺序恢复，避免结构变化时错位乱填
    const before = JSON.stringify(readFields())
    if (snap.fields.length && restoreFields(snap.fields) && JSON.stringify(readFields()) !== before) {
      notes.push('输入内容')
      changed = true
    }

    // 快照里开着弹窗、现在没有 → 组件内部状态拿不回来，不假装成功
    const dialogLost = snap.hadDialog && dialogs().length === 0
    if (!changed && dialogLost) return '刚才关闭的弹窗没法由我重新打开，请手动点原来的入口。'
    if (!changed) return '没有检测到可以撤回的界面变化。'
    return `已撤回：${notes.join('、')}。${dialogLost ? '（被关闭的弹窗没法自动重新打开，需要手动点开）' : ''}`
  }

  async function execute(name, rawArgs) {
    let args = rawArgs
    if (typeof args === 'string') {
      try {
        args = JSON.parse(args || '{}')
      } catch {
        args = {}
      }
    }
    if (!args || typeof args !== 'object') args = {}

    switch (name) {
      case 'ui_list_elements':
        return listElements()
      case 'ui_click':
        return click(args)
      case 'ui_type':
        return type(args)
      case 'ui_scroll':
        return scroll(args)
      case 'ui_back':
        return back()
      case 'ui_close_dialog':
        return closeDialog()
      case 'ui_undo':
        return undo()
      default:
        return `不支持的操作：${name}`
    }
  }

  return { execute, listElements }
}
