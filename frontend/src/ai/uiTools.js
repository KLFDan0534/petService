/**
 * 语音操作助手的界面工具：读当前界面元素、伪点击、填输入框、撤回。
 *
 * 第一性原理：AI 操作界面 = 读 DOM + 派发原生事件。本文件不依赖任何页面组件的配合，
 * 靠浏览器标准 API 完成；所有写操作都在浏览器内执行，后端拿不到也改不了任何业务数据。
 *
 * 安全兜底全部在代码层（不依赖提示词）：
 * 1. 采集清单时就把支付/付款/充值/密码类元素剔除，模型看不到它们；
 * 2. 执行点击、输入前再用 forbidReason() 校验一次，模型编造文字也点不到；
 * 3. 支付相关路由下（/payments、/wallet、/profile/payment-password）直接拒绝操作。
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
  '[role="switch"]',
].join(',')

/** 支付类文案：命中的元素一律不允许 AI 触碰。 */
const PAYMENT_PATTERN = /支付|付款|充值|收银台/

/** 支付相关路由：在这些页面 AI 不能点击/输入（只可以读和返回）。 */
const PAY_ROUTE_PATTERN = /^\/(payments|wallet|profile\/payment-password)(\/|$)/

/** 一次最多告诉模型多少个元素，避免清单过长拖慢语音回合。 */
const MAX_ELEMENTS = 120

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function normalize(text) {
  return String(text ?? '').replace(/\s+/g, '').toLowerCase()
}

/** 元素的完整可读文案（既用于展示也给支付规则匹配）。 */
function rawLabel(el) {
  return [
    el.getAttribute('aria-label'),
    el.getAttribute('title'),
    el.getAttribute('placeholder'),
    el.getAttribute('name'),
    // jsdom 没有实现 innerText，退回 textContent；浏览器里优先用渲染后的文本
    typeof el.innerText === 'string' ? el.innerText : el.textContent,
    el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' ? el.value : '',
  ].filter(Boolean).join(' ')
}

/** 给模型看的简短名称。 */
function labelOf(el) {
  return rawLabel(el).replace(/\s+/g, ' ').trim().slice(0, 30)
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
  if (PAYMENT_PATTERN.test(rawLabel(el))) return '支付、付款、充值相关的操作已被禁用，不能执行。'
  return null
}

/** 元素所在卡片/列表项的标题，帮模型区分"第二个服务"这类说法。 */
function contextOf(el) {
  const holder = el.closest('article, li, tr, [role="listitem"]')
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

/**
 * 创建界面工具集。
 * @param {{ currentRoute: { value: { path: string, fullPath: string } }, push: Function, back: Function }} router vue-router 实例
 */
export function createUiTools(router) {
  /** 短编号（e1、e2…）→ DOM 元素；每次采集重建，模型不能凭空编造元素。 */
  const refs = new Map()
  /** 撤回快照栈：每次 AI 改动界面前拍一张。 */
  const snapshots = []

  function isPayRoute() {
    return PAY_ROUTE_PATTERN.test(router.currentRoute.value.path || '')
  }

  // ───────────────────────── 采集 ─────────────────────────

  function collect() {
    refs.clear()
    document.querySelectorAll('[data-ai-ref]').forEach((el) => el.removeAttribute('data-ai-ref'))

    for (const el of document.querySelectorAll(INTERACTIVE_SELECTOR)) {
      if (refs.size >= MAX_ELEMENTS) break
      if (el.closest('[data-ai-ignore]')) continue
      if (!isVisible(el)) continue
      if (forbidReason(el)) continue
      const id = `e${refs.size + 1}`
      el.setAttribute('data-ai-ref', id)
      refs.set(id, el)
    }
  }

  function listElements() {
    collect()
    const route = router.currentRoute.value
    if (!refs.size) {
      return `当前页面：${route.path}。界面上没有可交互元素${isPayRoute() ? '（支付页面禁止操作）' : ''}。`
    }
    const lines = []
    for (const [id, el] of refs) {
      const parts = [`[${id}]`, tagOf(el), `"${labelOf(el)}"`]
      const ctx = contextOf(el)
      if (ctx) parts.push(`ctx=${ctx}`)
      parts.push(`pos=${positionOf(el)}`)
      if (el.disabled || el.getAttribute('aria-disabled') === 'true') parts.push('不可用')
      if ((el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') && el.value) parts.push(`值="${String(el.value).slice(0, 20)}"`)
      if (el.checked) parts.push('已勾选')
      lines.push(parts.join(' '))
    }
    return `当前页面：${route.path}，共 ${refs.size} 个可交互元素，按从上到下、从左到右排列：\n${lines.join('\n')}`
  }

  // ───────────────────────── 定位 ─────────────────────────

  /** 按文字找候选元素：完全匹配优先，其次包含匹配，保持 DOM 顺序。 */
  function candidates(text) {
    const q = normalize(text)
    if (!q) return []
    const exact = []
    const partial = []
    for (const [id, el] of refs) {
      const label = normalize(labelOf(el))
      if (!label) continue
      if (label === q) exact.push({ id, el })
      else if (label.includes(q) || (label.length >= 2 && q.includes(label))) partial.push({ id, el })
    }
    return exact.length ? exact : partial
  }

  function resolve(args) {
    // 页面刚跳转过：旧元素已脱离文档，重新采集一次
    if (!refs.size || [...refs.values()].every((el) => !document.contains(el))) collect()
    const id = args.id == null ? '' : String(args.id).trim()
    if (id && refs.has(id)) {
      const el = refs.get(id)
      if (document.contains(el) && isVisible(el)) return { el, label: labelOf(el) }
    }
    const text = args.text == null ? '' : String(args.text).trim()
    if (!text) return { error: '需要提供元素文字 text 或清单编号 id。' }
    const nth = Math.max(1, parseInt(args.nth, 10) || 1)
    const list = candidates(text)
    if (!list.length) {
      return { error: `界面上没有找到文字包含「${text}」的元素，${isPayRoute() ? '支付页面不提供操作。' : '请先重新读取界面清单。'}` }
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

  function restoreFields(fields) {
    const els = formFields()
    fields.forEach((field, index) => {
      const el = els[index]
      if (!el) return
      if ('checked' in field) {
        el.checked = field.checked
        el.dispatchEvent(new Event('change', { bubbles: true }))
      } else if (el.value !== field.value) {
        el.value = field.value
        el.dispatchEvent(new Event('input', { bubbles: true }))
        el.dispatchEvent(new Event('change', { bubbles: true }))
      }
    })
  }

  function dialogs() {
    return [...document.querySelectorAll('[role="dialog"], [aria-modal="true"]')]
      .filter((el) => isVisible(el) && !el.closest('[data-ai-ignore]'))
  }

  function dialogCloseButton(dialog) {
    return dialog.querySelector('button[aria-label="关闭"]')
      || dialog.querySelector('.app-dialog__close')
      || [...dialog.querySelectorAll('button')].find((btn) => /关闭|取消|^[×✕]$/.test(labelOf(btn)))
  }

  function snapshot() {
    const route = router.currentRoute.value
    snapshots.push({ fullPath: route.fullPath || route.path, hadDialog: dialogs().length > 0, fields: readFields() })
    if (snapshots.length > 10) snapshots.shift()
  }

  // ───────────────────────── 动作 ─────────────────────────

  async function click(args) {
    if (isPayRoute()) return '当前是支付相关页面，我不能帮你操作，请你自己来点。'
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
    if (isPayRoute()) return '当前是支付相关页面，我不能帮你操作，请你自己来点。'
    const value = args.value == null ? '' : String(args.value)
    const target = resolve(args)
    if (target.error) return target.error
    const el = target.el
    const reason = forbidReason(el)
    if (reason) return reason
    if (el.disabled || el.readOnly) return `「${target.label}」当前不能输入。`
    const tag = el.tagName
    if (tag !== 'INPUT' && tag !== 'TEXTAREA' && tag !== 'SELECT') return `「${target.label}」不是输入框，没法填写。`

    snapshot()
    if (tag === 'SELECT') {
      const option = [...el.options].find((item) =>
        item.value === value || normalize(item.textContent) === normalize(value))
        || [...el.options].find((item) => normalize(item.textContent).includes(normalize(value)))
      if (!option) return `下拉框「${target.label}」里没有「${value}」这个选项。`
      el.value = option.value
      el.dispatchEvent(new Event('change', { bubbles: true }))
    } else {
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
    const dialog = list[list.length - 1]
    const button = dialogCloseButton(dialog)
    if (!button) return '这个弹窗没有找到关闭按钮。'
    snapshot()
    button.click()
    await sleep(200)
    return '已关闭弹窗。'
  }

  async function undo() {
    const snap = snapshots.pop()
    if (!snap) return '没有可以撤回的操作。'
    if (!snap.hadDialog) {
      const button = [...dialogs()].reverse().map(dialogCloseButton).find(Boolean)
      if (button) {
        button.click()
        await sleep(180)
      }
    }
    if ((router.currentRoute.value.fullPath || router.currentRoute.value.path) !== snap.fullPath) {
      await router.push(snap.fullPath)
      await sleep(260)
    }
    restoreFields(snap.fields)
    return '已撤回上一步操作。'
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
