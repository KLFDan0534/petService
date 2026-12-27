/**
 * 通用 DOM 观测原语。
 *
 * 这一层只认识 HTML / ARIA 语义，不认识任何业务概念（不区分站点与行业）。
 * 换一个页面、换一个业务模块，本文件无需改动。
 */

/** 可交互元素选择器：语义标签 + ARIA 角色 + 可编辑区域。 */
export const INTERACTIVE_SELECTOR = [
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

/** 用点击而非填写操作的 input 类型。 */
const CLICK_ONLY_INPUT_TYPES = new Set(['checkbox', 'radio', 'button', 'submit', 'reset', 'file', 'image', 'range', 'color', 'hidden'])

/** 能带选中态的控件。 */
export const ACTIVE_SELECTOR = 'button, [role="button"], [role="tab"], [role="radio"], [role="checkbox"], [role="switch"], [role="option"]'

/** 选中态类名约定（语义 class + ARIA）。 */
const ACTIVE_CLASS_PATTERN = /(^|\s)(active|is-active|selected|is-selected)(\s|$)/

/** 弹窗兜底关闭按钮的整词文案（精确相等，不做包含匹配）。 */
export const DIALOG_CLOSE_WORDS = new Set(['关闭', '取消', '返回', '收起', '×', '✕', '✖'])

/** 一次最多观测多少个元素，避免快照过长拖慢语音回合。 */
export const MAX_ELEMENTS = 120

export function normalize(text) {
  return String(text ?? '').replace(/\s+/g, '').toLowerCase()
}

/** 渲染文本：浏览器用 innerText，jsdom（无 innerText）退回 textContent。 */
export function textOf(el) {
  const raw = typeof el.innerText === 'string' ? el.innerText : el.textContent
  return String(raw ?? '').replace(/\s+/g, ' ').trim()
}

/** label 的文字，但去掉里面包着的控件，避免把 select 的全部选项拼进标签。 */
function labelTextOf(label) {
  const clone = label.cloneNode(true)
  clone.querySelectorAll('select, input, textarea, option, button').forEach((node) => node.remove())
  return clone.textContent
}

/**
 * 元素的可读文本来源（不含自由输入的 value，用户内容不回传模型）：
 * aria-label / title / label 关联 / placeholder / name / 按钮型 value / 自身文本。
 */
export function labelParts(el) {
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
  if (!el.matches('select, textarea') && !isEditableHost(el)) push(textOf(el))
  return parts
}

export function labelOf(el) {
  return labelParts(el).join(' ').slice(0, 40)
}

export function tagOf(el) {
  const tag = el.tagName.toLowerCase()
  if (tag === 'input' && el.type && el.type !== 'text') return `input[${el.type}]`
  return tag
}

/** ARIA 语义角色：没有显式 role 时由标签推断。 */
export function roleOf(el) {
  const role = el.getAttribute('role')
  if (role) return role
  const tag = el.tagName.toLowerCase()
  if (tag === 'a') return 'link'
  if (tag === 'button' || tag === 'summary') return 'button'
  if (tag === 'select') return 'combobox'
  if (tag === 'textarea') return 'textbox'
  if (tag === 'input') {
    const type = (el.type || 'text').toLowerCase()
    if (type === 'checkbox') return 'checkbox'
    if (type === 'radio') return 'radio'
    if (type === 'date' || type === 'datetime-local' || type === 'month') return 'date'
    if (type === 'number') return 'spinbutton'
    if (type === 'search') return 'searchbox'
    if (type === 'submit' || type === 'button' || type === 'reset') return 'button'
    return 'textbox'
  }
  if (isEditableHost(el)) return 'textbox'
  return tag
}

export function isVisible(el) {
  const rect = el.getBoundingClientRect()
  if (rect.width <= 0 || rect.height <= 0) return false
  const style = getComputedStyle(el)
  return style.display !== 'none' && style.visibility !== 'hidden' && style.opacity !== '0'
}

export function isEditableHost(el) {
  const attr = el.getAttribute('contenteditable')
  return attr !== null && attr !== 'false'
}

/** 填写类（ui_type）还是动作类（ui_click）。通用规则，与业务无关。 */
export function isFillable(el) {
  const tag = el.tagName
  if (tag === 'TEXTAREA' || tag === 'SELECT') return true
  if (tag === 'INPUT') return !CLICK_ONLY_INPUT_TYPES.has((el.type || 'text').toLowerCase())
  return isEditableHost(el)
}

/** 下拉框可选项（排除空占位与禁用项）。 */
export function selectOptions(el) {
  if (!el.options) return []
  return [...el.options]
    .filter((option) => option.value !== '' && !option.disabled && !option.closest('optgroup[disabled]'))
    .map((option) => ({ value: option.value, text: option.textContent.replace(/\s+/g, ' ').trim() }))
    .filter((option) => option.text)
}

export function selectOptionsText(el) {
  const list = selectOptions(el)
  if (!list.length) return '暂无可选项'
  const shown = list.slice(0, 12).map((option) => option.text).join('、')
  return list.length > 12 ? `${shown} 等 ${list.length} 项` : shown
}

/**
 * 只回显结构化控件的当前值（下拉选中项、日期、勾选态），
 * 不回显自由输入的文字（隐私：姓名、电话、备注等不发给模型）。
 */
export function currentValueText(el) {
  if (el.tagName === 'SELECT') {
    const option = el.options[el.selectedIndex]
    if (!option || option.value === '') return '未选择'
    return option.textContent.replace(/\s+/g, ' ').trim()
  }
  if (el.tagName === 'INPUT' && (el.type === 'date' || el.type === 'datetime-local' || el.type === 'month')) {
    return el.value || '未填写'
  }
  if (isFillable(el)) return String(isEditableHost(el) ? el.textContent : el.value).trim() ? '已填写' : '未填写'
  return ''
}

/** 元素状态标签（观察事实，不含业务判断）。 */
export function stateFlags(el) {
  const flags = []
  if (el.getAttribute('aria-busy') === 'true') flags.push('busy')
  if (el.disabled || el.getAttribute('aria-disabled') === 'true') flags.push('disabled')
  if (el.readOnly) flags.push('readonly')
  if (el.required || el.getAttribute('aria-required') === 'true') flags.push('required')
  if (el.checked) flags.push('checked')
  if (document.activeElement === el) flags.push('focused')
  if (el.getAttribute('aria-selected') === 'true' || el.getAttribute('aria-pressed') === 'true'
    || el.getAttribute('aria-current') === 'true' || ACTIVE_CLASS_PATTERN.test(String(el.className ?? ''))) flags.push('selected')
  const rect = el.getBoundingClientRect()
  const height = window.innerHeight || 0
  if (height && (rect.top >= height || rect.bottom <= 0)) flags.push('offscreen')
  return flags
}

/** 所在卡片/列表项的标题，帮助模型区分同名元素。 */
export function contextOf(el) {
  const holder = el.closest('article, li, tr, [role="listitem"], [role="radio"]')
  if (!holder) return ''
  const heading = holder.querySelector('h1, h2, h3, h4, h5')
  return heading ? heading.textContent.replace(/\s+/g, ' ').trim().slice(0, 16) : ''
}

/** 元素中心相对视口的百分比位置。 */
export function positionOf(el) {
  const rect = el.getBoundingClientRect()
  const x = Math.round(((rect.left + rect.width / 2) / (window.innerWidth || 1)) * 100)
  const y = Math.round(((rect.top + rect.height / 2) / (window.innerHeight || 1)) * 100)
  return `${Math.min(100, Math.max(0, x))}%,${Math.min(100, Math.max(0, y))}%`
}

/** 元素稳定指纹：路由 + 标签 + 名称 + 链接 + 所属卡片标题 + 上下文。 */
export function identity(el, routePath) {
  const holder = el.closest('article, li, tr, [role="listitem"], [role="radio"]')
  const heading = holder?.querySelector('h1, h2, h3, h4, h5')?.textContent.trim()
  return JSON.stringify([routePath, tagOf(el), labelOf(el), el.getAttribute('href'), heading, contextOf(el)])
}

/** 稳定 ref 表：短编号 e1、e2… 单调递增且绝不复用；同一元素跨快照保持同一编号。 */
export const refs = new Map()
const identities = new WeakMap()
let refSeq = 0

/** 重新采集当前作用域：未变化的元素沿用原 ref，新出现的才分配新号。 */
export function collectRefs(selector, scope, maxElements, routePath, allowed) {
  const next = new Map()
  for (const el of (scope || document).querySelectorAll(selector)) {
    if (next.size >= maxElements) break
    if (el.closest('[data-ai-ignore], [aria-hidden="true"], [inert], [hidden]')) continue
    if (!isVisible(el)) continue
    if (allowed && !allowed(el, routePath)) continue
    let id = el.getAttribute('data-ai-ref')
    const key = identity(el, routePath)
    if (!id || refs.get(id) !== el || identities.get(el) !== key) {
      id = `e${++refSeq}`
      el.setAttribute('data-ai-ref', id)
      identities.set(el, key)
    }
    next.set(id, el)
  }
  for (const [id, el] of refs) {
    if (!next.has(id) && el.getAttribute('data-ai-ref') === id) el.removeAttribute('data-ai-ref')
  }
  refs.clear()
  for (const [id, el] of next) refs.set(id, el)
  return refs
}

/** 复核元素指纹是否仍与采集时一致（防重绘后旧编号撞到新元素）。 */
export function identityMatches(el, routePath) {
  return identities.get(el) === identity(el, routePath)
}

/** 按 Unicode 码点截断（不劈开 emoji 代理对）。 */
export function clipText(text, limit) {
  const s = String(text ?? '')
  if (s.length <= limit) return s
  const end = s.offsetByCodePoints(0, limit)
  return s.slice(0, end) + '…'
}

/** 长数字打码（避免联系方式、单号等进入上下文与日志）。 */
export function redactDigits(text) {
  return String(text ?? '').replace(/\d{6,}/g, (match) => `${match.slice(0, 2)}***${match.slice(-2)}`)
}

/** 页面可见文字摘要，跳过脚本/样式/表单值。 */
const SKIP_TEXT_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'TEMPLATE', 'SVG', 'CANVAS', 'SELECT', 'TEXTAREA'])
export function visibleTextOf(root, limit = 170) {
  if (!root) return ''
  const parts = []
  const walk = (node) => {
    if (parts.length && parts.join(' ').length >= limit) return
    if (node.nodeType === Node.TEXT_NODE) {
      const text = String(node.nodeValue ?? '').replace(/\s+/g, ' ').trim()
      if (text) parts.push(text)
      return
    }
    if (node.nodeType !== Node.ELEMENT_NODE) return
    if (SKIP_TEXT_TAGS.has(node.tagName)) return
    const style = getComputedStyle(node)
    if (style.display === 'none' || style.visibility === 'hidden') return
    if (node.closest('[data-ai-ignore], [aria-hidden="true"]')) return
    for (const child of node.childNodes) walk(child)
  }
  for (const child of root.childNodes) walk(child)
  return clipText(redactDigits(parts.join(' ').replace(/\s+/g, ' ').trim()), limit)
}
