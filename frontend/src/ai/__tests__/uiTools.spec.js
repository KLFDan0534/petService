import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createUiTools } from '@/ai/uiTools'

/** 假 router：push 会同步更新 currentRoute，back 只记录调用。 */
function mockRouter(path = '/services') {
  const route = { value: { path, fullPath: path } }
  return {
    route,
    currentRoute: route,
    push: vi.fn(async (to) => {
      route.value = { path: to.split('?')[0], fullPath: to }
    }),
    back: vi.fn(),
  }
}

const RECT = { width: 100, height: 24, top: 10, left: 10, right: 110, bottom: 34, x: 10, y: 10, toJSON() {} }

describe('语音操作助手的界面工具', () => {
  beforeEach(() => {
    document.body.innerHTML = ''
    window.history.replaceState(null, '')
    // jsdom 没有布局：所有元素都当成可见的 100x24 方块
    vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue(RECT)
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('清单带上卡片标题与位置，并剔除支付、密码和助手自身元素', async () => {
    document.body.innerHTML = `
      <article><h3>猫咪寄养</h3><button>立即预约</button></article>
      <article><h3>狗狗洗澡</h3><button>立即预约</button></article>
      <button>立即支付</button>
      <input type="password" placeholder="支付密码" />
      <div data-ai-ignore><button>语音操作</button></div>`

    const tools = createUiTools(mockRouter())
    const text = await tools.execute('ui_list_elements', {})

    expect(text).toContain('共 2 个可交互元素')
    expect(text).toContain('"立即预约"')
    expect(text).toContain('ctx=猫咪寄养')
    expect(text).toContain('ctx=狗狗洗澡')
    expect(text).toContain('pos=')
    expect(text).not.toContain('立即支付')
    expect(text).not.toContain('支付密码')
    expect(text).not.toContain('语音操作')
  })

  it('按文字和第几个点击：点中第二个“立即预约”', async () => {
    document.body.innerHTML = `
      <article><h3>猫</h3><button id="b1">立即预约</button></article>
      <article><h3>狗</h3><button id="b2">立即预约</button></article>
      <article><h3>兔</h3><button id="b3">立即预约</button></article>`
    const clicked = []
    document.querySelectorAll('button').forEach((btn) => btn.addEventListener('click', () => clicked.push(btn.id)))

    const tools = createUiTools(mockRouter())
    expect(await tools.execute('ui_list_elements', {})).toContain('共 3 个')
    const result = await tools.execute('ui_click', { text: '立即预约', nth: 2 })

    expect(clicked).toEqual(['b2'])
    expect(result).toContain('第 2 个「立即预约」')
  })

  it('模型不读清单直接点支付按钮：找不到（清单里已剔除），点不到任何东西', async () => {
    document.body.innerHTML = `<button id="pay">立即支付</button>`
    let paid = false
    document.getElementById('pay').addEventListener('click', () => { paid = true })

    const tools = createUiTools(mockRouter())
    const result = await tools.execute('ui_click', { text: '立即支付' })

    expect(result).toContain('没有找到')
    expect(paid).toBe(false)
  })

  it('支付相关页面上拒绝点击和输入', async () => {
    document.body.innerHTML = `<button>确认</button><input placeholder="备注" />`
    const router = mockRouter('/payments')
    const tools = createUiTools(router)

    expect(await tools.execute('ui_click', { text: '确认' })).toContain('支付相关页面')
    expect(await tools.execute('ui_type', { text: '备注', value: '随便' })).toContain('支付相关页面')
  })

  it('填输入框：触发 input 事件，且密码框不进入清单', async () => {
    document.body.innerHTML = `<input id="kw" placeholder="搜索服务" /><input type="password" placeholder="登录密码" />`
    const input = document.getElementById('kw')
    let seen = null
    input.addEventListener('input', () => { seen = input.value })

    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})
    expect(list).not.toContain('登录密码')

    const result = await tools.execute('ui_type', { text: '搜索服务', value: '洗澡' })
    expect(input.value).toBe('洗澡')
    expect(seen).toBe('洗澡')
    expect(result).toContain('填入「洗澡」')

    expect(await tools.execute('ui_type', { text: '登录密码', value: 'x' })).toContain('没有找到')
  })

  it('关闭弹窗：点击弹窗里的关闭按钮', async () => {
    document.body.innerHTML = `
      <div role="dialog" aria-modal="true">
        <h2>预约须知</h2>
        <button id="close" aria-label="关闭">×</button>
      </div>`
    let closed = false
    document.getElementById('close').addEventListener('click', () => { closed = true })

    const tools = createUiTools(mockRouter())
    expect(await tools.execute('ui_close_dialog', {})).toContain('已关闭弹窗')
    expect(closed).toBe(true)

    document.body.innerHTML = ''
    expect(await tools.execute('ui_close_dialog', {})).toContain('没有打开的弹窗')
  })

  it('撤回填写的输入内容', async () => {
    document.body.innerHTML = `<input id="kw" placeholder="搜索服务" />`
    const input = document.getElementById('kw')
    input.value = ''

    const tools = createUiTools(mockRouter())
    await tools.execute('ui_type', { text: '搜索服务', value: '洗澡' })
    expect(input.value).toBe('洗澡')

    expect(await tools.execute('ui_undo', {})).toContain('已撤回')
    expect(input.value).toBe('')
  })

  it('返回上一页：有历史才返回；撤回时能回到原来路由', async () => {
    const router = mockRouter('/services')
    window.history.replaceState({ back: '/dashboard' }, '')
    const tools = createUiTools(router)

    expect(await tools.execute('ui_back', {})).toContain('已返回上一页')
    expect(router.back).toHaveBeenCalledTimes(1)

    router.route.value = { path: '/orders', fullPath: '/orders' }
    expect(await tools.execute('ui_undo', {})).toContain('已撤回')
    expect(router.push).toHaveBeenCalledWith('/services')

    window.history.replaceState(null, '')
    expect(await tools.execute('ui_back', {})).toContain('没有上一页')
  })

  it('未知函数名一律拒绝', async () => {
    const tools = createUiTools(mockRouter())
    expect(await tools.execute('pay_order', { orderId: 1 })).toContain('不支持的操作')
  })
})
