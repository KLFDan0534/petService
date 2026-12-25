import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createUiTools } from '@/ai/uiTools'

/** 假 router：push 会同步更新 currentRoute，back 只记录调用。 */
function mockRouter(path = '/services') {
  const route = { value: { path, fullPath: path } }
  const routes = [
    { path: '/dashboard', name: 'Dashboard', meta: { layout: 'user' } },
    { path: '/services', name: 'Services', meta: { layout: 'user' } },
    { path: '/orders', name: 'Orders', meta: { layout: 'user', requiresAuth: true } },
    { path: '/coupons', name: 'Coupons', meta: { layout: 'user', requiresAuth: true } },
    { path: '/membership', name: 'Membership', meta: { layout: 'user', requiresAuth: true } },
    { path: '/payments', name: 'Payments', meta: { layout: 'user' } },
    { path: '/login', name: 'Login', meta: {} },
  ]
  return {
    route,
    currentRoute: route,
    push: vi.fn(async (to) => {
      const target =
        to && typeof to === 'object'
          ? (to.path || to.fullPath || (to.matched && to.matched.length ? to.matched[0].path : ''))
          : to
      route.value = { path: String(target).split('?')[0], fullPath: String(target) }
    }),
    back: vi.fn(),
    getRoutes: () => routes,
    resolve: (to) => {
      const match = routes.find((r) => r.path === to)
      return { matched: match ? [match] : [] }
    },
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

    expect(await tools.execute('ui_click', { text: '确认' })).toContain('资金相关页面')
    expect(await tools.execute('ui_type', { text: '备注', value: '随便' })).toContain('资金相关页面')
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

describe('语音操作助手的对抗式回归', () => {
  beforeEach(() => {
    document.body.innerHTML = ''
    window.history.replaceState(null, '')
    vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue(RECT)
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('取消订单弹窗没有关闭按钮：绝不能把「确认取消订单」当关闭按钮点掉', async () => {
    document.body.innerHTML = `
      <div role="dialog" aria-modal="true">
        <h2>取消这笔订单？</h2>
        <button id="keep">保留订单</button>
        <button id="cancel">确认取消订单</button>
      </div>`
    let cancelled = false
    document.getElementById('cancel').addEventListener('click', () => { cancelled = true })

    const tools = createUiTools(mockRouter())
    const result = await tools.execute('ui_close_dialog', {})

    expect(result).toContain('没有单独的关闭按钮')
    expect(cancelled).toBe(false)
  })

  it('关闭按钮只认整词：同时有「关闭」和「确认取消订单」时只点「关闭」', async () => {
    document.body.innerHTML = `
      <div role="dialog" aria-modal="true">
        <button id="close">关闭</button>
        <button id="confirm">确认取消订单</button>
      </div>`
    let closed = false
    let cancelled = false
    document.getElementById('close').addEventListener('click', () => { closed = true })
    document.getElementById('confirm').addEventListener('click', () => { cancelled = true })

    const tools = createUiTools(mockRouter())
    await tools.execute('ui_close_dialog', {})

    expect(closed).toBe(true)
    expect(cancelled).toBe(false)
  })

  it('aria-label 与文字相同的按钮不重复拼标签，精确匹配仍然命中', async () => {
    document.body.innerHTML = `
      <button aria-label="切换到夜间主题" title="切换到夜间主题">切换到夜间主题</button>
      <button aria-label="退出登录">退出登录</button>`

    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})

    expect(list).toContain('"切换到夜间主题"')
    expect(list).not.toContain('切换到夜间主题 切换到夜间主题')
    expect(await tools.execute('ui_click', { text: '退出登录' })).toContain('已点击「退出登录」')
  })

  it('弹窗打开后：底层按钮被遮罩挡住点不到，弹窗里的按钮能点到', async () => {
    document.body.innerHTML = `<button id="under">打开</button><div id="slot"></div>`
    let underClicked = false
    document.getElementById('under').addEventListener('click', () => { underClicked = true })
    const tools = createUiTools(mockRouter())
    await tools.execute('ui_list_elements', {}) // 采集时还没有弹窗

    document.getElementById('slot').innerHTML = `
      <div role="dialog" aria-modal="true"><button id="ok">弹窗确认</button></div>`
    let okClicked = false
    document.getElementById('ok').addEventListener('click', () => { okClicked = true })

    expect(await tools.execute('ui_click', { text: '打开' })).toContain('没有找到')
    expect(underClicked).toBe(false)

    const list = await tools.execute('ui_list_elements', {})
    expect(list).toContain('弹窗确认')
    expect(list).not.toContain('"打开"')

    expect(await tools.execute('ui_click', { text: '弹窗确认' })).toContain('已点击')
    expect(okClicked).toBe(true)
  })

  it('旧编号不复用：页面换了元素后，用旧编号不会点到新元素', async () => {
    document.body.innerHTML = `<button id="old">旧按钮</button>`
    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})
    const oldId = /\[(e\d+)\]/.exec(list)[1]

    document.body.innerHTML = `<button id="new">新按钮</button>`
    let newClicked = false
    document.getElementById('new').addEventListener('click', () => { newClicked = true })

    expect(await tools.execute('ui_click', { id: oldId })).toContain('编号已过期')
    expect(newClicked).toBe(false)
  })

  it('资金相关路由全部拒绝操作（充值/钱包/退款/支付密码）', async () => {
    document.body.innerHTML = `<button>确认</button>`
    const paths = ['/recharge', '/wallet', '/admin/wallets', '/admin/payments', '/refunds', '/profile/payment-password']
    for (const path of paths) {
      const tools = createUiTools(mockRouter(path))
      expect(await tools.execute('ui_click', { text: '确认' }), path).toContain('资金相关页面')
      expect(await tools.execute('ui_type', { text: '确认', value: 'x' }), path).toContain('资金相关页面')
    }
  })

  it('勾选框：ui_type 拒绝，ui_click 可切换', async () => {
    document.body.innerHTML = `<input type="checkbox" id="agree" aria-label="同意协议" />`
    const box = document.getElementById('agree')
    const tools = createUiTools(mockRouter())
    await tools.execute('ui_list_elements', {})

    expect(await tools.execute('ui_type', { text: '同意协议', value: 'true' })).toContain('勾选项')
    expect(box.checked).toBe(false)

    await tools.execute('ui_click', { text: '同意协议' })
    expect(box.checked).toBe(true)
  })

  it('label[for] 能带上标签文字；输入框里写着“支付”的备注不误伤、不回传', async () => {
    document.body.innerHTML = `<label for="remark">备注</label><input id="remark" value="支付方式：现金" />`
    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})

    expect(list).toContain('"备注"')
    expect(list).not.toContain('支付方式')

    const result = await tools.execute('ui_type', { text: '备注', value: '明天送' })
    expect(result).toContain('填入「明天送」')
    expect(document.getElementById('remark').value).toBe('明天送')
  })

  it('撤回筛选：分类按钮的 active 选中态会被点回', async () => {
    document.body.innerHTML = `
      <div role="group" aria-label="服务分类">
        <button id="all" class="s-chip active">全部 5</button>
        <button id="cat" class="s-chip">上门照护 2</button>
      </div>`
    const all = document.getElementById('all')
    const cat = document.getElementById('cat')
    all.addEventListener('click', () => { all.classList.add('active'); cat.classList.remove('active') })
    cat.addEventListener('click', () => { cat.classList.add('active'); all.classList.remove('active') })

    const tools = createUiTools(mockRouter())
    await tools.execute('ui_list_elements', {})
    await tools.execute('ui_click', { text: '上门照护' })
    expect(cat.classList.contains('active')).toBe(true)

    const result = await tools.execute('ui_undo', {})
    expect(result).toContain('筛选')
    expect(all.classList.contains('active')).toBe(true)
    expect(cat.classList.contains('active')).toBe(false)
  })

  it('列表重渲染后 nth 按当前 DOM 计算：不会点到旧清单残留的按钮', async () => {
    // 初始顺序 101、102、103、104（旧清单记住这 4 个）
    document.body.innerHTML = `
      <button data-svc="101">立即预约</button>
      <button data-svc="102">立即预约</button>
      <button data-svc="103">立即预约</button>
      <button data-svc="104">立即预约</button>`
    const old = Object.fromEntries([...document.querySelectorAll('button')].map((b) => [b.dataset.svc, b]))
    const clicked = []
    document.addEventListener('click', (event) => {
      const btn = event.target.closest?.('button[data-svc]')
      if (btn) clicked.push(btn.dataset.svc)
    })

    const tools = createUiTools(mockRouter())
    await tools.execute('ui_list_elements', {}) // 旧清单：101,102,103,104

    // 模拟筛选/撤回后的重排：101、102 是新建节点，103、104 复用了旧节点，当前顺序 101,103,104,102
    document.body.innerHTML = ''
    const wrap = document.createElement('div')
    const fresh = (svc) => {
      const btn = document.createElement('button')
      btn.dataset.svc = svc
      btn.textContent = '立即预约'
      return btn
    }
    wrap.append(fresh('101'), old['103'], old['104'], fresh('102'))
    document.body.appendChild(wrap)

    // 当前 DOM 的第 2 个「立即预约」是 103；按旧清单残留的 [103,104] 会错点到 104
    await tools.execute('ui_click', { text: '立即预约', nth: 2 })
    expect(clicked).toEqual(['103'])
  })

  it('撤回不了时不假装成功：关闭的弹窗不重开；路由失败不在错页乱填字段', async () => {
    document.body.innerHTML = `
      <div role="dialog" aria-modal="true">
        <button id="x" aria-label="关闭">×</button>
      </div>`
    document.getElementById('x').addEventListener('click', () => { document.body.innerHTML = '' })
    const tools = createUiTools(mockRouter())
    await tools.execute('ui_close_dialog', {})
    expect(await tools.execute('ui_undo', {})).toContain('没法由我重新打开')

    // 路由推送失败（比如权限守卫拦截）：不恢复字段、不谎称成功
    document.body.innerHTML = `<input id="q" placeholder="搜索服务" />`
    const input = document.getElementById('q')
    const router = mockRouter('/services')
    const tools2 = createUiTools(router)
    await tools2.execute('ui_type', { text: '搜索服务', value: '猫' })
    router.route.value = { path: '/other', fullPath: '/other' }
    router.push = vi.fn(async () => ({ type: 4 })) // 模拟导航被中止
    const result = await tools2.execute('ui_undo', {})
    expect(result).toContain('无法撤回')
    expect(input.value).toBe('猫')
  })

  it('ui_scroll：向下滚一屏、直达底部、回到顶部、到底后如实提示', async () => {
    document.body.innerHTML = `<button>立即开通</button>`
    const state = { y: 0 }
    Object.defineProperty(document.documentElement, 'scrollHeight', { configurable: true, value: 3000 })
    Object.defineProperty(window, 'scrollY', { configurable: true, get: () => state.y })
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation((options) => {
      state.y = Math.min(3000 - window.innerHeight, Math.max(0, options.top))
    })
    try {
      const tools = createUiTools(mockRouter('/membership'))
      const down = await tools.execute('ui_scroll', { direction: 'down' })
      expect(down).toContain('已向下滚动')
      expect(scrollTo).toHaveBeenLastCalledWith({ top: 576, behavior: 'smooth' }) // 768 * 0.75

      const bottom = await tools.execute('ui_scroll', { direction: 'bottom' })
      expect(bottom).toContain('页面底部')
      expect(state.y).toBe(2232)

      expect(await tools.execute('ui_scroll', { direction: 'down' })).toContain('已经到页面底部')
      const top = await tools.execute('ui_scroll', { direction: 'top' })
      expect(top).toContain('页面顶部')
      expect(state.y).toBe(0)
    } finally {
      delete document.documentElement.scrollHeight
      delete window.scrollY
    }
  })

  it('清单标注屏外元素、提示可以滚动、套餐卡按钮带 ctx、弹窗支付控件给明确提示', async () => {
    document.body.innerHTML = `
      <div role="radio"><h3>钻石会员</h3><button id="open">立即开通</button></div>
      <button id="far">查看详情</button>
      <div role="dialog" aria-modal="true">
        <h2>开通钻石会员</h2>
        <input type="password" placeholder="请输入 6 位支付密码" />
        <button>再想想</button>
        <button>余额支付 ¥99</button>
      </div>`
    document.getElementById('far').getBoundingClientRect = () => ({ ...RECT, top: 1200, bottom: 1224 })
    Object.defineProperty(document.documentElement, 'scrollHeight', { configurable: true, value: 3000 })
    Object.defineProperty(window, 'scrollY', { configurable: true, get: () => 0 })
    try {
      const tools = createUiTools(mockRouter('/membership'))
      const dialogList = await tools.execute('ui_list_elements', {})
      expect(dialogList).toContain('弹窗里有支付/密码控件')
      expect(dialogList).not.toContain('余额支付')
      expect(dialogList).not.toContain('立即开通')

      // 关掉弹窗看整页：屏外标记、滚动提示、套餐 ctx
      document.querySelector('[role="dialog"]').remove()
      const list = await tools.execute('ui_list_elements', {})
      expect(list).toContain('ctx=钻石会员')
      expect(list).toContain('屏外(下)')
      expect(list).toContain('可调用 ui_scroll 向下查看')
    } finally {
      delete document.documentElement.scrollHeight
      delete window.scrollY
    }
  })

  it('填写类控件不因 placeholder 含“退款/支付”被误杀：任意输入框/文本域都能进清单并填入', async () => {
    document.body.innerHTML = `
      <form>
        <textarea placeholder="输入您的问题，例如：退款规则是什么？"></textarea>
        <input aria-label="备注" placeholder="支付方式说明（选填）" />
        <button type="button" disabled>发送</button>
      </form>`
    const textarea = document.querySelector('textarea')
    const input = document.querySelector('input')
    const inputs = []
    textarea.addEventListener('input', () => inputs.push(textarea.value))
    input.addEventListener('input', () => inputs.push(input.value))

    const tools = createUiTools(mockRouter('/ai/chat'))
    const list = await tools.execute('ui_list_elements', {})
    expect(list).toContain('textarea "输入您的问题，例如：退款规则是什么？"')
    expect(list).toContain('input "备注 支付方式说明（选填）"')

    expect(await tools.execute('ui_type', { text: '输入您的问题', value: '我有哪些宠物' })).toContain('填入「我有哪些宠物」')
    expect(textarea.value).toBe('我有哪些宠物')
    expect(await tools.execute('ui_type', { text: '备注', value: '放门口' })).toContain('填入「放门口」')
    expect(input.value).toBe('放门口')
    expect(inputs).toEqual(['我有哪些宠物', '放门口'])
  })

  it('下拉框（任意 select）：点击不会选中，提示改用 ui_type；清单显示当前值与选项；ui_type 选中并触发 change', async () => {
    document.body.innerHTML = `
      <label>宠物
        <select id="pet">
          <option value="">请选择宠物</option>
          <option value="1">大黄 (金毛)</option>
          <option value="2">布丁 (缅因)</option>
        </select>
      </label>`
    const select = document.getElementById('pet')
    const changes = []
    select.addEventListener('change', () => changes.push(select.value))

    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})
    expect(list).toContain('select "宠物"')
    expect(list).toContain('当前=未选择')
    expect(list).toContain('选项=大黄 (金毛)、布丁 (缅因)')
    expect(list).not.toContain('请选择宠物、')

    const clickResult = await tools.execute('ui_click', { text: '宠物' })
    expect(clickResult).toContain('是下拉框')
    expect(clickResult).toContain('ui_type')
    expect(clickResult).toContain('大黄 (金毛)')
    expect(select.value).toBe('')
    expect(changes).toEqual([])

    const picked = await tools.execute('ui_type', { text: '宠物', value: '布丁' })
    expect(picked).toContain('选择「布丁 (缅因)」')
    expect(select.value).toBe('2')
    expect(changes).toEqual(['2'])

    const list2 = await tools.execute('ui_list_elements', {})
    expect(list2).toContain('当前=布丁 (缅因)')

    // “第二个/第2个”这类序号：按可选项顺序选（排除占位项）
    expect(await tools.execute('ui_type', { text: '宠物', value: '第一个' })).toContain('选择「大黄 (金毛)」')
    expect(select.value).toBe('1')
    expect(await tools.execute('ui_type', { text: '宠物', value: '第2个' })).toContain('选择「布丁 (缅因)」')
    expect(select.value).toBe('2')
    expect(await tools.execute('ui_type', { text: '宠物', value: '第5个' })).toContain('只有 2 个可选项')

    const bad = await tools.execute('ui_type', { text: '宠物', value: '兔子' })
    expect(bad).toContain('没有「兔子」')
    expect(bad).toContain('大黄 (金毛)')
  })

  it('输入框统一走 ui_type：点击只给指引；日期框支持今天/明天与多种格式；数字框提取数字', async () => {
    document.body.innerHTML = `
      <label>送达日期 <input id="d" type="date" /></label>
      <label>预订夜数 <input id="n" type="number" /></label>
      <label>备注 <input id="r" /></label>`
    const date = document.getElementById('d')
    const nights = document.getElementById('n')
    const remark = document.getElementById('r')
    const tools = createUiTools(mockRouter())

    const clickDate = await tools.execute('ui_click', { text: '送达日期' })
    expect(clickDate).toContain('日期框')
    expect(clickDate).toContain('ui_type')
    const clickRemark = await tools.execute('ui_click', { text: '备注' })
    expect(clickRemark).toContain('输入框')

    const pad = (v) => String(v).padStart(2, '0')
    const tomorrow = new Date()
    tomorrow.setDate(tomorrow.getDate() + 1)
    const tomorrowText = `${tomorrow.getFullYear()}-${pad(tomorrow.getMonth() + 1)}-${pad(tomorrow.getDate())}`
    expect(await tools.execute('ui_type', { text: '送达日期', value: '明天' })).toContain(`填入「${tomorrowText}」`)
    expect(date.value).toBe(tomorrowText)

    await tools.execute('ui_type', { text: '送达日期', value: '2027年1月5日' })
    expect(date.value).toBe('2027-01-05')
    expect(await tools.execute('ui_type', { text: '送达日期', value: '大概后天吧' })).toContain('需要日期')

    expect(await tools.execute('ui_type', { text: '预订夜数', value: '2晚' })).toContain('填入「2」')
    expect(nights.value).toBe('2')
    expect(await tools.execute('ui_type', { text: '预订夜数', value: '两晚' })).toContain('需要填数字')

    expect(await tools.execute('ui_type', { text: '备注', value: '放门口' })).toContain('填入「放门口」')
    expect(remark.value).toBe('放门口')
  })

  it('可编辑区域（contenteditable）同样能被采集、填写，点击时提示改用 ui_type', async () => {
    document.body.innerHTML = `<div contenteditable="true" aria-label="消息内容"></div>`
    const box = document.querySelector('[contenteditable]')
    const inputs = []
    box.addEventListener('input', () => inputs.push(box.textContent))

    const tools = createUiTools(mockRouter())
    const list = await tools.execute('ui_list_elements', {})
    expect(list).toContain('"消息内容"')

    const clickResult = await tools.execute('ui_click', { text: '消息内容' })
    expect(clickResult).toContain('文本框')
    expect(clickResult).toContain('ui_type')

    expect(await tools.execute('ui_type', { text: '消息内容', value: '你好' })).toContain('填入「你好」')
    expect(box.textContent).toBe('你好')
    expect(inputs).toEqual(['你好'])
  })

  it('点击后自动识别界面变化：打开弹窗/页面跳转给出下一步提示；弹窗内可继续选下拉框；找不到时提示先读弹窗清单', async () => {
    document.body.innerHTML = `
      <button id="open">立即预约 →</button>
      <button id="nav">打开个人中心</button>`
    document.getElementById('open').addEventListener('click', () => {
      const dialog = document.createElement('div')
      dialog.setAttribute('role', 'dialog')
      dialog.setAttribute('aria-modal', 'true')
      dialog.innerHTML = '<label>宠物<select><option value="">请选择宠物</option><option value="1">大黄 (金毛)</option><option value="2">布丁 (缅因)</option></select></label><button>取消</button>'
      document.body.appendChild(dialog)
    })
    const router = mockRouter('/services/1001')
    document.getElementById('nav').addEventListener('click', () => {
      router.route.value = { path: '/profile', fullPath: '/profile' }
    })
    const tools = createUiTools(router)

    const opened = await tools.execute('ui_click', { text: '立即预约' })
    expect(opened).toContain('已点击「立即预约 →」')
    expect(opened).toContain('已打开弹窗')
    expect(opened).toContain('ui_list_elements')

    // 弹窗打开后，页面底层按钮找不到时提示"当前有弹窗"并让模型先读弹窗清单
    const missing = await tools.execute('ui_click', { text: '立即预约' })
    expect(missing).toContain('当前有弹窗')
    expect(missing).toContain('ui_list_elements')

    // 弹窗里的下拉框按选项文字选中（"第二个宠物"对应的操作）
    const picked = await tools.execute('ui_type', { text: '宠物', value: '布丁' })
    expect(picked).toContain('选择「布丁 (缅因)」')

    // 关掉弹窗后点击会跳转的按钮：结果里带跳转提示，模型才能接着走下一步
    document.querySelector('[role="dialog"]').remove()
    const navigated = await tools.execute('ui_click', { text: '打开个人中心' })
    expect(navigated).toContain('页面已跳转到 /profile')
  })

  it('ui_context：返回路径/标题/弹窗/页面文字摘要（排除助手浮窗）；清单头部带页面标题与弹窗标题', async () => {
    document.body.innerHTML = `
      <main>
        <h1>标准寄养（小型犬）</h1>
        <p>￥88 / 晚 · 测试宠物店 · 独立单间，24 小时看护</p>
        <button>立即预约</button>
      </main>
      <div data-ai-ignore><button>语音操作</button><p>助手浮窗文字</p></div>`
    const tools = createUiTools(mockRouter('/services/1001'))

    const ctx1 = await tools.execute('ui_context', {})
    expect(ctx1).toContain('当前页面：/services/1001「标准寄养（小型犬）」')
    expect(ctx1).toContain('弹窗：无')
    expect(ctx1).toContain('页面文字：')
    expect(ctx1).toContain('￥88 / 晚')
    expect(ctx1).not.toContain('助手浮窗文字')
    expect(ctx1).toContain('ui_list_elements')

    const list1 = await tools.execute('ui_list_elements', {})
    expect(list1).toContain('当前页面：/services/1001「标准寄养（小型犬）」')

    // 打开弹窗：上下文以弹窗为主，带弹窗标题、弹窗文字和支付控件提示
    document.body.insertAdjacentHTML('beforeend', `
      <div role="dialog" aria-modal="true">
        <h2>开通钻石会员</h2>
        <p>确认后从钱包余额扣款，支付成功立即生效。</p>
        <input type="password" placeholder="请输入 6 位支付密码" />
        <button>再想想</button>
      </div>`)
    const ctx2 = await tools.execute('ui_context', {})
    expect(ctx2).toContain('弹窗：「开通钻石会员」打开中')
    expect(ctx2).toContain('弹窗文字：')
    expect(ctx2).toContain('确认后从钱包余额扣款')
    expect(ctx2).toContain('弹窗里有支付/密码控件')
    expect(ctx2).not.toContain('￥88 / 晚') // 弹窗打开时只给弹窗信息，页面文字不混入

    const list2 = await tools.execute('ui_list_elements', {})
    expect(list2).toContain('当前有弹窗「开通钻石会员」')
  })

  it('上下文脱敏与可见性：长数字打码、隐藏元素不进入摘要、资金页不推正文、digest 随 query 与弹窗变化', async () => {
    document.body.innerHTML = `
      <main>
        <h1>订单详情</h1>
        <p>联系人 13812345678，订单号 202612250001，金额 88 元</p>
        <p style="display:none">隐藏的旧标题不该出现</p>
        <div aria-hidden="true">装饰文字</div>
        <script>var secret = '脚本内容'</script>
      </main>`
    const router = mockRouter('/orders/1')
    const tools = createUiTools(router)
    const ctx = await tools.execute('ui_context', {})
    expect(ctx).toContain('当前页面：/orders/1「订单详情」')
    expect(ctx).toContain('13****78')
    expect(ctx).toContain('20****01')
    expect(ctx).toContain('88 元')
    expect(ctx).not.toContain('13812345678')
    expect(ctx).not.toContain('202612250001')
    expect(ctx).not.toContain('隐藏的旧标题不该出现')
    expect(ctx).not.toContain('装饰文字')
    expect(ctx).not.toContain('脚本内容')

    // 资金相关页面：不把页面正文推给模型
    const payTools = createUiTools(mockRouter('/payments'))
    const payCtx = await payTools.execute('ui_context', {})
    expect(payCtx).toContain('资金相关页面')
    expect(payCtx).not.toContain('页面文字')
    expect(payCtx).not.toContain('联系人')

    // digest：query 变化、弹窗打开（含内容）都会变化，用来判断是否需要重新推送
    const digest1 = tools.context().digest
    router.route.value = { path: '/orders/1', fullPath: '/orders/1?tab=2' }
    const digest2 = tools.context().digest
    expect(digest2).not.toBe(digest1)
    document.body.insertAdjacentHTML('beforeend', `
      <div role="dialog" aria-modal="true">
        <h2>确认取消订单</h2>
        <p>取消后不可恢复</p>
        <button>确认取消</button>
      </div>`)
    const digest3 = tools.context().digest
    expect(digest3).toContain('确认取消订单')
    expect(digest3).not.toBe(digest2)
  })

  describe('ui_navigate 页面导航', () => {
    it('ui_navigate_pages 列出用户端可跳转页面，不含登录/错误页与资金页', async () => {
      const tools = createUiTools(mockRouter('/services'))
      const list = await tools.execute('ui_navigate_pages', {})
      expect(list).toContain('/membership（需登录） Membership')
      expect(list).toContain('/coupons（需登录） Coupons')
      expect(list).toContain('/dashboard Dashboard')
      expect(list).not.toContain('/login')
      expect(list).not.toContain('/payments')
    })

    it('ui_navigate 按路径跳转，路径写对则真的切换并返回结果', async () => {
      const router = mockRouter('/services')
      const tools = createUiTools(router)
      const result = await tools.execute('ui_navigate', { to: '/membership' })
      expect(router.push).toHaveBeenCalledTimes(1)
      expect(router.route.value.path).toBe('/membership')
      expect(result).toContain('/membership')
      expect(result).toContain('已进入')
    })

    it('ui_navigate 拒绝不以 / 开头的路径', async () => {
      const tools = createUiTools(mockRouter('/services'))
      const result = await tools.execute('ui_navigate', { to: 'membership' })
      expect(result).toContain('以 / 开头')
    })

    it('ui_navigate 对不存在的路径给出指引，而不是猜', async () => {
      const tools = createUiTools(mockRouter('/services'))
      const result = await tools.execute('ui_navigate', { to: '/no-such-page' })
      expect(result).toContain('没有对应的页面')
      expect(result).toContain('ui_navigate_pages')
    })

    it('ui_navigate 在当前页时直接说明，不重复跳转', async () => {
      const router = mockRouter('/membership')
      const tools = createUiTools(router)
      const result = await tools.execute('ui_navigate', { to: '/membership' })
      expect(router.push).not.toHaveBeenCalled()
      expect(result).toContain('当前已经在 /membership')
    })

    it('ui_navigate 拒绝进入资金相关页面（代码层拦截，不靠提示词）', async () => {
      const router = mockRouter('/services')
      const tools = createUiTools(router)
      const result = await tools.execute('ui_navigate', { to: '/payments' })
      expect(result).toContain('资金相关页面不能进入')
      expect(router.push).not.toHaveBeenCalled()
    })

    it('跳转被守卫拦截时如实告知，不假装成功', async () => {
      const router = mockRouter('/services')
      // 模拟路由守卫拒绝：push 后当前路由不变
      router.push = vi.fn(async () => false)
      const tools = createUiTools(router)
      const result = await tools.execute('ui_navigate', { to: '/membership' })
      expect(result).toContain('无法进入 /membership')
      expect(router.route.value.path).toBe('/services')
    })
  })
})
