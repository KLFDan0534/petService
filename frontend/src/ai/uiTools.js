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

/** 可交互元素选择器（语义标签 + ARIA 角色 + 可编辑区域；不针对任何具体页面/组件写死）。 */
const INTERACTIVE_SELECTOR = [
  'button',
  'a[href]',
  'input:not([type="hidden"])',
  'select',
  'textarea',
  'summary',
  '[contenteditable]:not([contenteditable="false"])',
  '[role="button"]',
  '[role="tab"]',
  '[role="option"]',
  '[role="menuitem"]',
  '[role="link"]',
  '[role="checkbox"]',
  '[role="radio"]',
  '[role="switch"]',
].join(',')

/** 用"点击"而不是"填写"操作的 input 类型（其余 input 都是填写类控件）。 */
const CLICK_ONLY_INPUT_TYPES = new Set(['checkbox', 'radio', 'button', 'submit', 'reset', 'file', 'image', 'range', 'color', 'hidden'])

/** 日期填写的口语换算（今天/明天/后天）。 */
const DATE_OFFSETS = { 今天: 0, 今日: 0, 明天: 1, 明日: 1, 后天: 2, 大后天: 3 }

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

/** label 的文字，但去掉里面包着的控件（选项、输入框等）：select 包在 label 里时不能把全部选项拼进标签。 */
function labelTextOf(label) {
  const clone = label.cloneNode(true)
  clone.querySelectorAll('select, input, textarea, option, button').forEach((node) => node.remove())
  return clone.textContent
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
    for (const label of el.labels) push(labelTextOf(label))
  } else if (el.id) {
    for (const label of document.querySelectorAll('label[for]')) {
      if (label.htmlFor === el.id) push(labelTextOf(label))
    }
  }
  push(el.getAttribute('placeholder'))
  push(el.getAttribute('name'))
  if (el.matches('input[type="submit"], input[type="button"]')) push(el.value)
  if (el.tagName !== 'SELECT') push(textOf(el)) // select 的 innerText 是所有选项，不是标签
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

/** 是否可编辑区域（contenteditable）。 */
function isEditableHost(el) {
  const attr = el.getAttribute('contenteditable')
  return attr !== null && attr !== 'false'
}

/**
 * 这是"填写类"控件（用 ui_type 操作）还是"动作类"控件（用 ui_click 操作）。
 * 通用规则：所有 text/number/date/… 输入框、文本域、下拉框、可编辑区域都算填写类；
 * 勾选框/单选框/按钮型 input 仍算动作类（点一下切换/触发）。
 */
function isFillable(el) {
  const tag = el.tagName
  if (tag === 'TEXTAREA' || tag === 'SELECT') return true
  if (tag === 'INPUT') return !CLICK_ONLY_INPUT_TYPES.has((el.type || 'text').toLowerCase())
  return isEditableHost(el)
}

/** 下拉框的可选项（排除 value 为空的占位项）。 */
function selectOptions(el) {
  return [...el.options]
    .filter((option) => option.value !== '')
    .map((option) => ({ value: option.value, text: option.textContent.replace(/\s+/g, ' ').trim() }))
    .filter((option) => option.text)
}

function selectOptionsText(el) {
  const list = selectOptions(el)
  if (!list.length) return '暂无可选项'
  const shown = list.slice(0, 12).map((option) => option.text).join('、')
  return list.length > 12 ? `${shown} 等 ${list.length} 项` : shown
}

/** 填写类控件当前的值（只回显下拉选中项 / 日期，不回显自由输入的文字）。 */
function currentValueText(el) {
  if (el.tagName === 'SELECT') {
    const option = el.options[el.selectedIndex]
    if (!option || option.value === '') return '未选择'
    return option.textContent.replace(/\s+/g, ' ').trim()
  }
  if (el.tagName === 'INPUT' && (el.type === 'date' || el.type === 'datetime-local' || el.type === 'month')) {
    return el.value || '未填写'
  }
  return ''
}

/** 中文数字（够用于选项序号）。 */
const CN_NUM = { 一: 1, 二: 2, 两: 2, 三: 3, 四: 4, 五: 5, 六: 6, 七: 7, 八: 8, 九: 9, 十: 10 }

/** "第二个" / "第2个" / "2项" / "2" → 2；不是序号返回 null。 */
function parseOrdinal(raw) {
  const text = String(raw ?? '').trim().replace(/\s+/g, '')
  const match = text.match(/^第?([一二两三四五六七八九十]|\d+)(?:个|项|只|条|张)?$/)
  if (!match) return null
  const token = match[1]
  const n = /^\d+$/.test(token) ? Number(token) : CN_NUM[token]
  return n && n >= 1 ? n : null
}

/** 把"今天/明天/后天"或 2026-12-26 / 2026年12月26日 / 2026/12/26 统一成 YYYY-MM-DD；认不出返回 null。 */
function resolveDateValue(raw) {
  const text = String(raw ?? '').trim()
  const pad = (n) => String(n).padStart(2, '0')
  if (Object.prototype.hasOwnProperty.call(DATE_OFFSETS, text)) {
    const d = new Date()
    d.setDate(d.getDate() + DATE_OFFSETS[text])
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  }
  const match = text.match(/^(\d{4})[年\-/.](\d{1,2})[月\-/.](\d{1,2})日?$/)
  if (!match) return null
  return `${match[1]}-${pad(Number(match[2]))}-${pad(Number(match[3]))}`
}

/**
 * 能否被 AI 操作：返回 null 表示允许，否则返回拒绝理由。
 * 支付/资金关键词只拦"动作类"控件（按钮/链接/role=button 等）；
 * 填写类控件（输入框/文本域/下拉框）只拦密码框——它们的 placeholder 或标签里出现"退款/支付"
 * 只是说明文字（例如聊天输入框提示“退款规则是什么？”），不代表资金动作，不能被误杀。
 */
function forbidReason(el) {
  if (el.matches('input[type="password"]')) return '密码输入框不能由我填写。'
  if (isFillable(el)) return null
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

/** 弹窗标题：优先标题元素，其次 aria-label。 */
function dialogTitleOf(dialog) {
  if (!dialog) return ''
  const heading = dialog.querySelector('h1, h2, h3, [role="heading"]')
  const title = heading ? textOf(heading) : (dialog.getAttribute('aria-label') || '')
  return String(title || '').replace(/\s+/g, ' ').trim().slice(0, 30)
}

/** 文字摘要里要跳过的标签。 */
const SKIP_TEXT_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'TEMPLATE', 'SVG', 'CANVAS'])

/** 按 Unicode 码点截断（不劈开 emoji 代理对），超长加省略号。 */
function clipText(text, limit) {
  const chars = Array.from(String(text || ''))
  return chars.length > limit ? `${chars.slice(0, limit).join('')}…` : chars.join('')
}

/** 页面文字脱敏：6 位及以上的连续数字（手机号、订单号、证件号、交接码等）只保留首尾两位。 */
function redactDigits(text) {
  return String(text || '').replace(/\d{6,}/g, (match) => `${match.slice(0, 2)}****${match.slice(-2)}`)
}

/**
 * 收集 root 内"可见"的文字：跳过助手浮窗（data-ai-ignore）、脚本样式、
 * display:none / visibility:hidden / opacity:0 / aria-hidden 的节点（v-show 隐藏的菜单不会被抓进来）。
 */
function visibleTextOf(root, limit = 170) {
  if (!root) return ''
  const pieces = []
  let total = 0
  const walk = (node) => {
    if (total > limit * 2) return
    if (node.nodeType === 3) {
      const text = String(node.nodeValue || '').replace(/\s+/g, ' ').trim()
      if (text) {
        pieces.push(text)
        total += text.length + 1
      }
      return
    }
    if (node.nodeType !== 1) return
    if (SKIP_TEXT_TAGS.has(node.tagName) || node.hasAttribute('data-ai-ignore')) return
    if (node.getAttribute('aria-hidden') === 'true') return
    const style = getComputedStyle(node)
    if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') return
    for (const child of node.childNodes) walk(child)
  }
  walk(root)
  return pieces.join(' ')
}

/** 区域的可读文字摘要：只取可见文字 → 长数字脱敏 → 按码点截断。 */
function textSnippetOf(root, limit = 170) {
  return clipText(redactDigits(visibleTextOf(root, limit)), limit)
}

/** 页面主内容容器（布局里的 main / role=main；没有就用 body）。 */
function mainRoot() {
  return document.querySelector('main, [role="main"]') || document.body
}

/** 页面标题：主内容里第一个可见的 h1，其次 document.title。 */
function pageTitleOf() {
  const main = mainRoot()
  const headings = main ? [...main.querySelectorAll('h1')] : []
  const visible = headings.find((el) => {
    const rect = el.getBoundingClientRect()
    return rect.width > 0 && rect.height > 0
  })
  const title = visible ? textOf(visible) : (document.title || '')
  return clipText(String(title || '').replace(/\s+/g, ' ').trim(), 30)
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

  /**
   * 当前界面上下文摘要（给模型"看"的页面/弹窗/文字信息）：
   * - text：路径、标题、弹窗标题与弹窗文字（或页面文字摘要）、资金页/支付控件提示；
   * - digest：只含"结构"（路径 + 标题 + 弹窗），用于判断界面是否实质变化（页面文字流式变化时不算）。
   */
  function context() {
    const route = router.currentRoute.value
    const path = route.path || ''
    const fullPath = route.fullPath || path
    const pageTitle = pageTitleOf()
    const scope = dialogScope()
    const lines = [`当前页面：${path}${pageTitle ? `「${pageTitle}」` : ''}`]
    let dialogText = ''
    if (scope) {
      const title = dialogTitleOf(scope)
      dialogText = textSnippetOf(scope, 140)
      lines.push(`弹窗：「${title || '未命名弹窗'}」打开中，只能操作弹窗里的元素${dialogText ? `｜弹窗文字：${dialogText}` : ''}`)
      if (dialogHasBlockedPayment(scope)) {
        lines.push('提示：弹窗里有支付/密码控件，已被禁止由我操作，需要用户自己输入支付密码完成支付')
      }
    } else {
      lines.push('弹窗：无')
      // 资金相关页面不把正文（金额、账单等）推给模型
      if (!isPayRoute()) {
        const pageText = textSnippetOf(mainRoot(), 170)
        if (pageText) lines.push(`页面文字：${pageText}`)
      }
    }
    if (isPayRoute()) lines.push('资金相关页面：只能查看和返回，不能点击或填写')
    // digest 用于判断"界面是否实质变化"：包含 fullPath（query 变化也算换页）与弹窗内容快照（金额/文字变化）
    const dialogKey = scope
      ? `${dialogTitleOf(scope)}|${dialogHasBlockedPayment(scope) ? 1 : 0}|${dialogText.slice(0, 60)}`
      : 'none'
    return { text: lines.join('\n'), digest: `${fullPath}|${pageTitle}|${dialogKey}` }
  }

  function listElements() {
    collect()
    const route = router.currentRoute.value
    const scope = dialogScope()
    const pageTitle = pageTitleOf()
    const notes = []
    if (scope) {
      const title = dialogTitleOf(scope)
      notes.push(title ? `当前有弹窗「${title}」，只列出弹窗内元素` : '当前有弹窗，只列出弹窗内元素')
    }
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
    const head = `当前页面：${route.path}${pageTitle ? `「${pageTitle}」` : ''}`
    if (!refs.size) return `${head}。界面上没有可交互元素${suffix}。`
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
      const current = currentValueText(el)
      if (current) parts.push(`当前=${current}`)
      if (el.tagName === 'SELECT') parts.push(`选项=${selectOptionsText(el)}`)
      lines.push(parts.join(' '))
    }
    return `${head}${suffix}，共 ${refs.size} 个可交互元素，按从上到下、从左到右排列：\n${lines.join('\n')}`
  }

  /** ui_context：只需要页面/弹窗概况时的轻量函数（不用读整个控件清单）。 */
  function pageContextText() {
    return `${context().text}\n需要可点击/可填写的控件清单时，调用 ui_list_elements。`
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
      const scope = dialogScope()
      const hint = isPayRoute()
        ? '（资金相关页面不提供操作）'
        : (scope ? '（当前有弹窗，只能操作弹窗里的元素，请先调用 ui_list_elements 重新读取清单）' : '，请先重新读取界面清单')
      return { error: `界面上没有找到文字包含「${text}」的元素${hint}。` }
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

  /** 对填写类控件点了 ui_click 时，给出通用指引（点击不会输入/选中，改用 ui_type）。 */
  function fillGuidance(el, label) {
    if (el.tagName === 'SELECT') {
      return `「${label}」是下拉框，点它不会选中任何选项。请改用 ui_type：text 填「${label}」，value 填要选的选项文字（可选：${selectOptionsText(el)}）。`
    }
    let kind = '输入框'
    if (el.tagName === 'TEXTAREA' || isEditableHost(el)) kind = '文本框'
    else if (el.type === 'date') kind = '日期框'
    return `「${label}」是${kind}，点它不会输入内容。请改用 ui_type：text 填「${label}」，value 填要填写的内容。`
  }

  /** 当前页面状态的简要快照：路由 + 可见弹窗数量（用于点击后判断界面有没有变化）。 */
  function pageState() {
    const route = router.currentRoute.value
    return { fullPath: route.fullPath || route.path || '', dialogs: dialogs().length }
  }

  /** 点击后等界面变化（路由跳转或弹窗开/关）：变了立刻返回，最多等 maxMs。 */
  async function waitPageChange(before, maxMs = 450) {
    const deadline = Date.now() + maxMs
    let now = pageState()
    while (Date.now() < deadline && now.fullPath === before.fullPath && now.dialogs === before.dialogs) {
      await sleep(50)
      now = pageState()
    }
    return now
  }

  async function click(args) {
    if (isPayRoute()) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    const target = resolve(args)
    if (target.error) return target.error
    const reason = forbidReason(target.el)
    if (reason) return reason
    if (target.el.disabled) return `「${target.label}」当前不可用（可能还有必填项没填）。`
    // 通用规则：输入框/文本域/下拉框/可编辑区域的正确操作是 ui_type，不是点击
    if (isFillable(target.el)) return fillGuidance(target.el, target.label)
    const before = pageState()
    snapshot()
    target.el.scrollIntoView?.({ block: 'center' })
    target.el.focus?.()
    target.el.click()
    const after = await waitPageChange(before)
    const base = target.nth && target.nth > 1 ? `已点击第 ${target.nth} 个「${target.label}」。` : `已点击「${target.label}」。`
    // 通用反馈：把界面变化明确告诉模型，模型才会接着读弹窗/新页面并继续下一步
    const notes = []
    if (after.fullPath !== before.fullPath) notes.push(`页面已跳转到 ${after.fullPath}`)
    if (after.dialogs > before.dialogs) notes.push('已打开弹窗，请调用 ui_list_elements 查看弹窗里的内容，再继续下一步')
    else if (after.dialogs < before.dialogs) notes.push('弹窗已关闭')
    return notes.length ? `${base}（${notes.join('；')}）` : base
  }

  async function type(args) {
    if (isPayRoute()) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    let value = args.value == null ? '' : String(args.value)
    const target = resolve(args)
    if (target.error) return target.error
    const el = target.el
    const reason = forbidReason(el)
    if (reason) return reason
    if (el.disabled || el.readOnly) return `「${target.label}」当前不能输入。`
    if (!isFillable(el)) {
      if (el.matches('input[type="checkbox"], input[type="radio"], [role="checkbox"], [role="radio"]')) {
        return `「${target.label}」是勾选项，请用“点击”来切换。`
      }
      return `「${target.label}」不是可填写的控件，请用 ui_click 点击。`
    }
    const tag = el.tagName

    if (tag === 'SELECT') {
      const all = [...el.options]
      const q = normalize(value)
      const real = selectOptions(el)
      // 1) 选项值或选项文字完全一致；2) "第N个"按可选项顺序取；3) 文字包含
      let chosen = all.find((item) => item.value === value || normalize(item.textContent) === q)
      if (chosen) chosen = { value: chosen.value, text: chosen.textContent.replace(/\s+/g, ' ').trim() }
      if (!chosen) {
        const ordinal = parseOrdinal(value)
        if (ordinal != null) {
          if (ordinal > real.length) {
            return `下拉框「${target.label}」只有 ${real.length} 个可选项，没有第 ${ordinal} 个，可选：${selectOptionsText(el)}。`
          }
          chosen = real[ordinal - 1]
        }
      }
      if (!chosen) {
        const partial = all.find((item) => q && normalize(item.textContent).includes(q))
        if (partial) chosen = { value: partial.value, text: partial.textContent.replace(/\s+/g, ' ').trim() }
      }
      if (!chosen) {
        return `下拉框「${target.label}」里没有「${value}」这个选项，可选：${selectOptionsText(el)}（也可以说“第几个”）。`
      }
      snapshot()
      el.value = chosen.value
      el.dispatchEvent(new Event('change', { bubbles: true }))
      await sleep(150)
      return `已在下拉框「${target.label}」选择「${chosen.text}」。`
    }

    if (isEditableHost(el) && tag !== 'TEXTAREA') {
      snapshot()
      el.focus?.()
      el.textContent = value
      el.dispatchEvent(new Event('input', { bubbles: true }))
      await sleep(150)
      return `已在「${target.label}」填入「${value.slice(0, 30)}」。`
    }

    // 日期/数字输入框做通用规整：口语日期 → YYYY-MM-DD、带单位的数字 → 纯数字
    if (tag === 'INPUT' && el.type === 'date') {
      const resolved = resolveDateValue(value)
      if (!resolved) return `「${target.label}」需要日期，请用 YYYY-MM-DD（例如 2026-12-26），或者说今天/明天/后天。`
      if (el.min && resolved < el.min) return `「${target.label}」最早只能选 ${el.min}，${resolved} 太早了。`
      if (el.max && resolved > el.max) return `「${target.label}」最晚只能选 ${el.max}，${resolved} 太晚了。`
      value = resolved
    } else if (tag === 'INPUT' && el.type === 'number') {
      const number = value.match(/-?\d+(?:\.\d+)?/)
      if (!number) return `「${target.label}」需要填数字，「${value}」里没有数字。`
      value = number[0]
    }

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
    await sleep(150)
    return `已在「${target.label}」填入「${value.slice(0, 30)}」。`
  }

  // ───────────────────────── 导航 ─────────────────────────
  // 跨页跳转 = 改变当前路由。第一性原理：点击是"操作当前页元素"，导航是"切换页面"，
  // 是两个正交的原语。没有导航原语，跨页就只能靠页面里恰好存在的入口链接——
  // 入口不存在（如 /services 页没有会员中心链接）时，AI 就只能停在当前页。

  /**
   * 当前可跳转的页面清单（由路由表动态生成，不硬编码具体页面）。
   * 只保留用户端页面：layout 为 user，排除登录/错误页、资金相关页、未注入的动态路由。
   */
  function navPages() {
    let routes = []
    try {
      routes = router.getRoutes?.() ?? []
    } catch {
      routes = []
    }
    const items = routes.filter((route) => {
      if (route.path.startsWith('/login') || route.path.startsWith('/register') || route.path.startsWith('/forget-password')) return false
      if (route.path.startsWith('/403') || route.path.startsWith('/404') || route.path.startsWith('/500') || route.path.startsWith('/503')) return false
      if (PAY_ROUTE_PATTERN.test(route.path)) return false
      return route.meta?.layout === 'user'
    }).map((route) => {
      const label = route.name && route.name !== route.path.slice(1) ? route.name : route.path
      const needsAuth = route.meta?.requiresAuth
      return `${route.path}${needsAuth ? '（需登录）' : ''} ${label}`
    })
    if (!items.length) return '当前没有可跳转的页面。'
    return `可跳转页面（用 ui_navigate 跳转，to 填下面的路径）：\n${items.join('\n')}`
  }

  /**
   * 导航到指定路径。参数 to：目标页面路径，如 /membership。
   * 使用 router.push 走应用自身的路由守卫（登录态/角色校验仍然生效），
   * 跳转后界面由 Vue 重新渲染，模型再读一次清单即可继续。
   */
  async function navigate(args) {
    const raw = args.to == null ? '' : String(args.to).trim()
    if (!raw.startsWith('/')) return '要跳转的目标需要以 / 开头的完整路径，例如 /membership。'
    if (isPayRoute() || PAY_ROUTE_PATTERN.test(raw)) return '资金相关页面不能进入，请你自己操作。'
    const here = router.currentRoute.value
    if ((here.fullPath || here.path) === raw) return `当前已经在 ${raw}。`
    const target = router.resolve(raw)
    if (!target.matched || !target.matched.length) {
      return `路径 ${raw} 没有对应的页面，请先调用 ui_navigate_pages 看可跳转的页面。`
    }
    snapshot()
    try {
      const result = await router.push(target)
      if (result === false || result === undefined) {
        // vue-router 在守卫拒绝时返回失败；按实际结果判断
        if ((router.currentRoute.value.fullPath || router.currentRoute.value.path) !== raw) {
          return `无法进入 ${raw}（可能缺少登录态或权限），请先处理登录或换个页面。`
        }
      }
    } catch {
      return `无法进入 ${raw}（可能被路由守卫拦截或没有权限）。`
    }
    await sleep(320)
    const now = router.currentRoute.value
    const current = now.fullPath || now.path || ''
    if (!current.startsWith(raw)) {
      return `跳转被拦截：现在在 ${current}，没有进入 ${raw}。`
    }
    return `已进入 ${raw}。请调用 ui_list_elements 重新读取当前页面的元素清单，再继续下一步。`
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
      case 'ui_context':
        return pageContextText()
      case 'ui_click':
        return click(args)
      case 'ui_type':
        return type(args)
      case 'ui_scroll':
        return scroll(args)
      case 'ui_navigate_pages':
        return navPages()
      case 'ui_navigate':
        return navigate(args)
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

  return { execute, listElements, context }
}
