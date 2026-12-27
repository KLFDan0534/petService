/**
 * 通用界面动作原语。
 *
 * 只有「观测 / 点击 / 填写 / 滚动 / 导航 / 撤回 / 确认」这些与业务无关的动词，
 * 参数里不含任何业务名词。业务意图由语音模型基于语义快照自行规划。
 *
 * 代码层安全保证（不依赖提示词）：
 * - 资金/密码控件与资金路由一律拒绝；
 * - 不可逆动作必须先走 ui_confirm 两阶段闸门；
 * - 执行前复核元素指纹、可见性与遮挡，重绘后旧 ref 立即失效；
 * - 写入后回读校验，点击后回报页面变化。
 */

import {
  ACTIVE_SELECTOR, DIALOG_CLOSE_WORDS, identityMatches, isFillable,
  isVisible, labelOf, labelParts, normalize, redactDigits, selectOptions, selectOptionsText,
  textOf,
} from './dom'
import { canInteract, readyTarget, waitFor } from './actionRuntime'
import {
  forbidReason, isConfirmSpeech, isPayRoute, navigationAllowed, riskOf,
} from './policy'
import { createSnapshot } from './snapshot'

const DATE_OFFSETS = { 今天: 0, 今日: 0, 明天: 1, 明日: 1, 后天: 2, 大后天: 3, today: 0, tomorrow: 1 }
const CN_NUM = { 一: 1, 二: 2, 两: 2, 三: 3, 四: 4, 五: 5, 六: 6, 七: 7, 八: 8, 九: 9, 十: 10 }
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function parseOrdinal(raw) {
  const text = String(raw ?? '').trim().replace(/\s+/g, '')
  const match = text.match(/^第?([一二两三四五六七八九十]|\d+)(?:个|项|只|条|张)?$/)
  if (!match) return null
  const token = match[1]
  const n = /^\d+$/.test(token) ? Number(token) : CN_NUM[token]
  return n && n >= 1 ? n : null
}

function resolveDateValue(raw) {
  const text = String(raw ?? '').trim().toLowerCase()
  const pad = (value) => String(value).padStart(2, '0')
  if (Object.prototype.hasOwnProperty.call(DATE_OFFSETS, text)) {
    const date = new Date()
    date.setDate(date.getDate() + DATE_OFFSETS[text])
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
  }
  const match = text.match(/^(\d{4})[年\-/.](\d{1,2})[月\-/.](\d{1,2})日?$/)
  return match ? `${match[1]}-${pad(Number(match[2]))}-${pad(Number(match[3]))}` : null
}

export function createUiTools(router) {
  const snapshot = createSnapshot(router)
  const routePath = () => router.currentRoute.value.path || ''
  const snapshots = []
  /** 不可逆动作的待确认队列（会话级，跨轮保留，不绑定任何业务）。 */
  let pendingConfirm = null

  function isActive(el) {
    return el.getAttribute('aria-pressed') === 'true'
      || el.getAttribute('aria-selected') === 'true'
      || el.getAttribute('aria-current') === 'true'
      || el.getAttribute('aria-checked') === 'true'
      || /(^|\s)(active|is-active|selected|is-selected)(\s|$)/.test(String(el.className ?? ''))
  }

  function readFields() {
    return [...document.querySelectorAll('input:not([type="hidden"]):not([type="password"]), select, textarea')]
      .filter((el) => !el.closest('[data-ai-ignore]'))
      .map((el) => (el.type === 'checkbox' || el.type === 'radio' ? { checked: el.checked } : { value: el.value }))
  }

  function restoreFields(fields) {
    const els = [...document.querySelectorAll('input:not([type="hidden"]):not([type="password"]), select, textarea')]
      .filter((el) => !el.closest('[data-ai-ignore]'))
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

  function activeControls() {
    const list = []
    const seen = new Map()
    for (const el of document.querySelectorAll(ACTIVE_SELECTOR)) {
      if (!isVisible(el) || el.closest('[data-ai-ignore]') || !isActive(el)) continue
      const text = labelParts(el).join(' ')
      const key = normalize(text)
      const nth = (seen.get(key) || 0) + 1
      seen.set(key, nth)
      list.push({ text, nth })
    }
    return list
  }

  function findByLabel(text, nth) {
    const query = normalize(text)
    if (!query) return null
    const matches = [...document.querySelectorAll(ACTIVE_SELECTOR)]
      .filter((el) => !el.closest('[data-ai-ignore]') && isVisible(el) && normalize(labelParts(el).join(' ')) === query)
    return matches[nth - 1] || null
  }

  function snapshotState() {
    snapshots.push({
      fullPath: router.currentRoute.value.fullPath || routePath(),
      hadDialog: snapshot.dialogs().length > 0,
      fields: readFields(),
      active: activeControls(),
    })
    if (snapshots.length > 10) snapshots.shift()
  }

  function dialogCloseButton(dialog) {
    const explicit = dialog.querySelector('button[aria-label="关闭"]') || dialog.querySelector('.app-dialog__close')
    if (explicit) return explicit
    return [...dialog.querySelectorAll('button')]
      .find((btn) => DIALOG_CLOSE_WORDS.has(textOf(btn).replace(/\s+/g, ''))) || null
  }

  function roleOf(el) {
    return el.getAttribute('role') || (el.tagName === 'A' ? 'link' : el.tagName === 'BUTTON' ? 'button' : el.tagName.toLowerCase())
  }

  /** 按 ref 或文字在最新快照中定位元素。 */
  function resolve(args) {
    const ref = args.ref == null ? '' : String(args.ref).trim()
    const text = args.text == null ? '' : String(args.text).trim()
    const role = args.role == null ? '' : String(args.role).trim().toLowerCase()
    const currentRefs = snapshot.collect()
    const scope = snapshot.dialogScope()

    if (ref) {
      const el = currentRefs.get(ref)
      if (el && el.isConnected && isVisible(el) && (!scope || scope.contains(el)) && identityMatches(el, routePath())) {
        return { el, ref, label: labelOf(el) }
      }
      return { error: `元素编号 ${ref} 已过期或不在当前作用域，请重新调用 ui_snapshot。` }
    }
    if (!text && !role) return { error: '需要提供 ref、text 或 role 来定位元素。' }

    const list = []
    for (const [id, el] of currentRefs) {
      if (!el.isConnected || !isVisible(el)) continue
      if (scope && !scope.contains(el)) continue
      const label = normalize(labelParts(el).join(' '))
      if (role && !roleOf(el).includes(role)) continue
      if (text && label !== normalize(text) && !label.includes(normalize(text))) continue
      list.push({ ref: id, el, exact: label === normalize(text) })
    }
    const exact = list.filter((item) => item.exact)
    const ordered = exact.length ? exact : list
    if (!ordered.length) return { error: `当前界面没有找到匹配的元素${text ? `「${redactDigits(text)}」` : ''}，请重新调用 ui_snapshot。` }
    const nth = args.nth == null ? 1 : Number(args.nth)
    if (!Number.isSafeInteger(nth) || nth < 1) return { error: '序号必须是从 1 开始的整数。' }
    if (nth > ordered.length) return { error: `匹配到 ${ordered.length} 个元素，没有第 ${nth} 个。` }
    if (ordered.length > 1 && args.nth == null) {
      const choices = ordered.slice(0, 5).map(({ ref: id, el }) => `[ref=${id}] ${redactDigits(labelOf(el))}`)
      return { error: `匹配到多个元素，未执行。请用 ref 指定：${choices.join('、')}` }
    }
    const hit = ordered[nth - 1]
    return { el: hit.el, ref: hit.ref, label: labelOf(hit.el), confidence: exact.length ? 'high' : 'partial' }
  }

  function pageState() {
    return { fullPath: router.currentRoute.value.fullPath || routePath(), dialogs: snapshot.dialogs().length }
  }

  async function waitPageChange(before, active, changed) {
    await waitFor(() => {
      const now = pageState()
      return now.fullPath !== before.fullPath || now.dialogs !== before.dialogs || changed()
    }, active, 450)
    return pageState()
  }

  /** 通用点击：遮挡检测 + 指纹复核 + 页面变化反馈。 */
  async function click(args, active, guard, confirmed = false) {
    if (isPayRoute(routePath())) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    const target = resolve(args)
    if (target.error) { guard?.trace?.('invalid_target'); return target.error }
    const reason = forbidReason(target.el, routePath())
    if (reason) return reason
    const risk = riskOf('ui_click', target.label, routePath())
    if (risk === 'blocked') return '涉及资金或破坏性操作已被禁用，不能执行。'
    if (risk === 'irreversible' && !confirmed) {
      pendingConfirm = { name: 'ui_click', args: { ref: target.ref } }
      guard?.trace?.('await_confirmation')
      return `「${redactDigits(target.label)}」是不可逆操作，已暂停。请让用户明确确认后再调用 ui_confirm。`
    }
    const button = target.el
    const scope = snapshot.dialogScope()
    const unchanged = () => active() && button.isConnected && isVisible(button) && scope === snapshot.dialogScope()
      && (!scope || scope.contains(button)) && !isPayRoute(routePath()) && !forbidReason(button, routePath())
      && identityMatches(button, routePath())
    if (!unchanged()) return '操作已取消或界面已变化，未点击。'
    if (button.disabled || button.getAttribute('aria-disabled') === 'true') {
      return `「${redactDigits(target.label)}」当前不可用。${snapshot.notices().at(-1) || '请重新读取界面快照。'}`
    }
    if (isFillable(button)) {
      return `「${redactDigits(target.label)}」是填写类控件，请用 ui_type 填写，而不是 ui_click。`
    }
    const ready = await readyTarget(() => button, unchanged, snapshot.dialogScope)
    if (!ready || !unchanged()) { guard?.trace?.('blocked'); return '控件被遮挡、不可用或页面已变化，未点击。' }
    const before = pageState()
    const previousNotices = snapshot.noticeSnapshot()
    const previousSelection = isActive(button) || button.checked === true
    const selectionChanged = () => button.isConnected && (isActive(button) || button.checked === true) !== previousSelection
    snapshotState()
    button.focus?.({ preventScroll: true })
    if (!unchanged() || !canInteract(button, scope)) return '控件状态已变化，未点击。'
    button.click()
    const after = await waitPageChange(before, active, () => selectionChanged() || !button.isConnected)
    const feedback = isPayRoute(routePath()) ? [] : snapshot.notices(previousNotices)
    const notes = []
    if (selectionChanged()) notes.push(previousSelection ? '已取消选中' : '已选中')
    if (feedback.length) notes.push(`页面提示：${feedback.join('；')}`)
    if (after.fullPath !== before.fullPath) notes.push(`页面已跳转到 ${after.fullPath}`)
    if (after.dialogs > before.dialogs) notes.push('已打开弹窗，请调用 ui_snapshot 读取新界面')
    else if (after.dialogs < before.dialogs) notes.push('弹窗已关闭')
    if (!notes.length) guard?.trace?.('unknown')
    const base = `已点击「${redactDigits(target.label)}」。`
    return notes.length ? `${base}（${notes.join('；')}）` : `${base}未检测到跳转或弹窗变化，业务结果未确认。`
  }

  /** 通用填写：原型 setter 派发事件 + 回读校验。 */
  async function type(args, active, write = {}) {
    if (isPayRoute(routePath())) return '当前是资金相关页面，我不能帮你操作，请你自己来点。'
    let value = args.value == null ? '' : String(args.value)
    const target = resolve(args)
    if (target.error) return target.error
    const el = target.el
    const reason = forbidReason(el, routePath())
    if (reason) return reason
    const risk = riskOf('ui_type', target.label, routePath())
    if (risk === 'blocked') return '涉及资金或破坏性操作已被禁用，不能执行。'
    if (risk === 'irreversible' && !write.confirmed) {
      pendingConfirm = { name: 'ui_type', args: { ref: target.ref, value } }
      return `「${redactDigits(target.label)}」是不可逆操作，已暂停。请让用户明确确认后再调用 ui_confirm。`
    }
    const scope = snapshot.dialogScope()
    if (!active() || !el.isConnected || !isVisible(el) || (scope && !scope.contains(el))) return '页面或指令已变化，未填写。'
    if (el.readOnly) return `「${redactDigits(target.label)}」只读，请跳过。`
    if (el.disabled || el.getAttribute('aria-disabled') === 'true') return `「${redactDigits(target.label)}」当前不能输入。`
    if (!isFillable(el)) {
      if (el.matches('input[type="checkbox"], input[type="radio"], [role="checkbox"], [role="radio"]')) {
        return `「${redactDigits(target.label)}」是勾选项，请用 ui_click 切换。`
      }
      return `「${redactDigits(target.label)}」不是可填写控件，请用 ui_click。`
    }
    const unchanged = () => active() && el.isConnected && scope === snapshot.dialogScope() && identityMatches(el, routePath())
    const ready = await readyTarget(() => el, unchanged, snapshot.dialogScope)
    if (!ready || !unchanged() || !canInteract(el, scope)) return '控件被遮挡、不可用或页面已变化，未填写。'
    const tag = el.tagName

    if (tag === 'SELECT') {
      const query = normalize(value)
      const real = selectOptions(el)
      let chosen = real.find((item) => item.value === value || normalize(item.text) === query)
      if (!chosen) {
        const ordinal = parseOrdinal(value)
        if (ordinal != null) chosen = ordinal <= real.length ? real[ordinal - 1] : null
      }
      if (!chosen) {
        const partial = real.filter((item) => query && normalize(item.text).includes(query))
        if (partial.length > 1) return `匹配到多个选项，未选择。可选：${selectOptionsText(el)}。`
        chosen = partial[0]
      }
      if (!chosen) return `下拉框「${redactDigits(target.label)}」里没有「${redactDigits(value)}」，可选：${selectOptionsText(el)}（也可用"第几个"）。`
      el.scrollIntoView?.({ block: 'center', behavior: 'instant' })
      if (el.value !== chosen.value) {
        snapshotState()
        el.value = chosen.value
        el.dispatchEvent(new Event('input', { bubbles: true }))
        el.dispatchEvent(new Event('change', { bubbles: true }))
      }
      return verifyWrite(el, chosen.value, target.label, `已在「${redactDigits(target.label)}」选择「${redactDigits(chosen.text)}」。`, write)
    }

    if (el.hasAttribute('contenteditable') && tag !== 'TEXTAREA') {
      snapshotState()
      el.focus?.()
      el.textContent = value
      el.dispatchEvent(new Event('input', { bubbles: true }))
      return verifyWrite(el, value, target.label, `已在「${redactDigits(target.label)}」填入「${redactDigits(value.slice(0, 30))}」。`, write)
    }

    if (tag === 'INPUT' && el.type === 'date') {
      const resolved = resolveDateValue(value)
      if (!resolved) return `「${redactDigits(target.label)}」需要日期，请用 YYYY-MM-DD，或说今天/明天/后天。`
      if (el.min && resolved < el.min) return `「${redactDigits(target.label)}」最早只能选 ${el.min}。`
      if (el.max && resolved > el.max) return `「${redactDigits(target.label)}」最晚只能选 ${el.max}。`
      value = resolved
    } else if (tag === 'INPUT' && el.type === 'number') {
      const number = value.match(/-?\d+(?:\.\d+)?/)
      if (!number) return `「${redactDigits(target.label)}」需要数字。`
      value = number[0]
    }
    if (el.maxLength >= 0 && value.length > el.maxLength) return `「${redactDigits(target.label)}」不能超过 ${el.maxLength} 个字符。`

    const description = /password|tel|textarea/i.test(`${el.type} ${tag}`)
      ? `「${redactDigits(target.label)}」已填写。`
      : `已在「${redactDigits(target.label)}」填入「${redactDigits(value.slice(0, 30))}」。`
    el.scrollIntoView?.({ block: 'center', behavior: 'instant' })
    if (el.value === value) return verifyWrite(el, value, target.label, description, write)
    snapshotState()
    const proto = tag === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype
    const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set
    el.focus?.()
    if (setter) setter.call(el, value)
    else el.value = value
    el.dispatchEvent(new Event('input', { bubbles: true }))
    el.dispatchEvent(new Event('change', { bubbles: true }))
    el.blur?.()
    return verifyWrite(el, value, target.label, description, write)
  }

  async function verifyWrite(el, expected, label, description, write) {
    await sleep(80)
    const actual = el.hasAttribute('contenteditable') ? el.textContent : el.value
    if (!el.isConnected || (snapshot.dialogScope() && !snapshot.dialogScope().contains(el))
      || actual !== expected || el.validity?.valid === false) {
      return `「${redactDigits(label)}」写入未通过校验或已变化，请重新读取界面快照。`
    }
    write.verified = true
    return description
  }

  /** 通用滚动：方向或把目标元素滚到视口中间。 */
  async function scroll(args) {
    const text = args.text == null ? '' : String(args.text).trim()
    if (text) {
      snapshot.collect()
      const hit = resolve({ text })
      if (hit.error) return `界面上没有找到「${redactDigits(text)}」，请先调用 ui_snapshot。`
      hit.el.scrollIntoView?.({ block: 'center', behavior: 'smooth' })
      await sleep(450)
      return `已把「${redactDigits(hit.label)}」滚动到屏幕中间。`
    }
    const raw = String(args.direction ?? 'down').trim().toLowerCase()
    const direction = ['down', 'up', 'top', 'bottom'].includes(raw) ? raw : 'down'
    const target = snapshot.dialogScope() || document.scrollingElement || document.documentElement
    const isWindow = target === document.scrollingElement || target === document.documentElement
    const viewport = isWindow ? (window.innerHeight || 0) : target.clientHeight
    const max = Math.max(0, (target.scrollHeight || 0) - viewport)
    const top = isWindow ? (window.scrollY ?? target.scrollTop ?? 0) : (target.scrollTop || 0)
    if (max <= 0) return '当前页面没有可滚动的内容。'
    const step = Math.max(200, Math.round(viewport * 0.75))
    const goal = direction === 'down' ? Math.min(max, top + step)
      : direction === 'up' ? Math.max(0, top - step)
        : direction === 'top' ? 0 : max
    if (Math.abs(goal - top) <= 2) return direction === 'down' || direction === 'bottom' ? '已经到页面底部了。' : '已经到页面顶部了。'
    target.scrollTo?.({ top: goal, behavior: 'smooth' })
    if (isWindow) window.scrollTo?.(0, goal)
    else target.scrollTop = goal
    await sleep(450)
    const after = isWindow ? (window.scrollY ?? target.scrollTop ?? 0) : (target.scrollTop || 0)
    return `已滚动，当前位置约 ${Math.round((after / max) * 100)}%。`
  }

  /** 按描述查找元素，只返回观测结果（ref + 置信度），不执行动作。 */
  function find(args) {
    const result = resolve(args)
    if (result.error) return result.error
    const scope = snapshot.dialogScope()
    return `匹配到 [ref=${result.ref}] ${roleOf(result.el)} "${redactDigits(result.label)}"（置信度：${result.confidence || 'high'}）${scope ? '，位于当前弹窗内' : ''}。请基于最新快照操作。`
  }

  /** 可跳转的静态路由清单（由路由表动态生成，不硬编码页面）。 */
  function navPages() {
    let routes = []
    try { routes = router.getRoutes?.() ?? [] } catch { routes = [] }
    const items = routes.filter((route) => {
      if (/^\/(login|register|forget-password|403|404|500|503)/.test(route.path)) return false
      if (isPayRoute(route.path) || route.path.includes(':')) return false
      return route.meta?.layout === 'user'
    }).map((route) => {
      const label = route.name && route.name !== route.path.slice(1) ? route.name : route.path
      return `${route.path}${route.meta?.requiresAuth ? '（需登录）' : ''} ${label}`
    })
    return items.length ? `可跳转页面（用 ui_navigate 跳转，to 填路径）：\n${items.join('\n')}` : '当前没有可跳转的页面。'
  }

  async function navigate(args) {
    const check = navigationAllowed(args.to, router)
    if (!check.ok) return check.reason
    const raw = String(args.to).trim()
    const here = router.currentRoute.value
    if ((here.fullPath || here.path) === raw) return `当前已经在 ${raw}。`
    snapshotState()
    try {
      const result = await router.push(check.target)
      if (result === false || result === undefined) {
        if ((router.currentRoute.value.fullPath || router.currentRoute.value.path) !== raw) {
          return `无法进入 ${raw}（可能缺少登录态或权限）。`
        }
      }
    } catch {
      return `无法进入 ${raw}（可能被路由守卫拦截或没有权限）。`
    }
    await sleep(320)
    const current = router.currentRoute.value.fullPath || routePath()
    if (!current.startsWith(raw)) return `跳转被拦截：现在在 ${current}，没有进入 ${raw}。`
    return `已进入 ${raw}。请调用 ui_snapshot 重新读取当前界面。`
  }

  async function back() {
    if (!window.history.state?.back) return '现在已经是第一个页面，没有上一页。'
    snapshotState()
    router.back()
    await sleep(320)
    return '已返回上一页，请调用 ui_snapshot 读取当前界面。'
  }

  async function closeDialog() {
    const list = snapshot.dialogs()
    if (!list.length) return '当前没有打开的弹窗。'
    const button = dialogCloseButton(list[list.length - 1])
    if (!button) return '这个弹窗没有单独的关闭按钮，需要你手动选一下。'
    snapshotState()
    button.click()
    await sleep(200)
    return '已关闭弹窗。'
  }

  async function undo() {
    const snap = snapshots.pop()
    if (!snap) return '没有可以撤回的操作。'
    const notes = []
    let changed = false
    if (!snap.hadDialog) {
      const button = [...snapshot.dialogs()].reverse().map(dialogCloseButton).find(Boolean)
      if (button) { button.click(); await sleep(180); notes.push('弹窗'); changed = true }
    }
    const here = router.currentRoute.value.fullPath || routePath()
    if (here !== snap.fullPath) {
      try {
        const failure = await router.push(snap.fullPath)
        if (failure) return '页面已变化，无法撤回上一步操作。'
      } catch { return '页面已变化，无法撤回上一步操作。' }
      await sleep(240)
      notes.push('页面')
      changed = true
    }
    const restoredActive = (() => {
      let count = 0
      for (const item of snap.active) {
        const el = findByLabel(item.text, item.nth)
        if (el && !isActive(el) && !el.disabled && !forbidReason(el, routePath())) {
          el.click(); count += 1
        }
      }
      return count
    })()
    if (restoredActive) { notes.push('筛选'); changed = true; await sleep(120) }
    const before = JSON.stringify(readFields())
    if (snap.fields.length && restoreFields(snap.fields) && JSON.stringify(readFields()) !== before) {
      notes.push('输入内容')
      changed = true
    }
    const dialogLost = snap.hadDialog && snapshot.dialogs().length === 0
    if (!changed && dialogLost) return '刚才关闭的弹窗没法由我重新打开，请手动点原来的入口。'
    if (!changed) return '没有检测到可以撤回的界面变化。'
    return `已撤回：${notes.join('、')}。${dialogLost ? '（被关闭的弹窗需要手动点开）' : ''}`
  }

  /** 通用不可逆闸门第二阶段：执行用户已确认的待定动作。 */
  async function confirmPending(args, active, guard) {
    const speech = args?.speech || ''
    if (!speech || !isConfirmSpeech(speech)) {
      pendingConfirm = null
      return '已取消待确认操作，未执行。'
    }
    const pending = pendingConfirm
    pendingConfirm = null
    if (!pending) return '没有待确认的操作。'
    const current = resolve({ ref: pending.args.ref })
    if (current.error) return `界面已变化，${current.error} 未执行。`
    const risk = riskOf(pending.name, current.label, routePath())
    if (risk === 'blocked') return '涉及资金或破坏性操作已被禁用，不能执行。'
    if (risk !== 'irreversible') return '该操作当前已不再是不可逆操作，请重新发起。'
    return pending.name === 'ui_click'
      ? click({ ref: current.ref }, active, guard, true)
      : type({ ...pending.args, ref: current.ref }, active, { confirmed: true })
  }

  /** 统一分发表：只有通用原语。 */
  async function execute(name, rawArgs, active = () => true, guard = null) {
    let args = rawArgs
    if (typeof args === 'string') {
      try { args = JSON.parse(args || '{}') } catch { args = {} }
    }
    if (!args || typeof args !== 'object') args = {}
    switch (name) {
      case 'ui_snapshot': return snapshot.context(guard?.userEvents || [])
      case 'ui_find': return find(args)
      case 'ui_click': return click(args, active, guard)
      case 'ui_type': {
        const write = {}
        const result = await type(args, active, write)
        if (guard && !write.verified) guard.failedWrite = true
        return result
      }
      case 'ui_scroll': return scroll(args)
      case 'ui_navigate_pages': return navPages()
      case 'ui_navigate': return navigate(args)
      case 'ui_back': return back()
      case 'ui_close_dialog': return closeDialog()
      case 'ui_undo': return undo()
      case 'ui_confirm': return confirmPending(args, active, guard)
      default: return `不支持的操作：${name}`
    }
  }

  function clearPending() { pendingConfirm = null }
  function hasPending() { return Boolean(pendingConfirm) }

  return { execute, snapshot, clearPending, hasPending }
}
