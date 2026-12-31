import { test, expect } from '@playwright/test'

const BASE = 'http://localhost:5173'

// 重放约束：正向用例使用重放专用宠物 109（RepeatGuardPet145124，owner=login 用户）。
// 同一宠物在重叠日期窗口只能存在一个有效订单（业务正确行为）。
// 本用例会在下单前动态挑选第一个与既有订单无重叠的未来窗口，因此可连续重跑；
// 若需彻底清理历史 E2E 订单，可执行 SQL：
//   DELETE FROM order_snapshot_wsh WHERE order_id_wsh IN (
//     SELECT id_wsh FROM pet_order_wsh WHERE pet_id_wsh IN (1, 109) AND order_no_wsh LIKE 'ORD2026%');
//   DELETE FROM pet_order_wsh WHERE pet_id_wsh IN (1, 109) AND order_no_wsh LIKE 'ORD2026%';
function isoDate(offsetDays) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

// 通过 owner 的订单列表计算 pet 109 的既有占用窗口（半开区间 [start, end)），
// 返回最早一个不与任何占用窗口重叠的 (startDate, endDate) 未来窗口。
async function freeBookingWindow(page) {
  const orders = await page.evaluate(async () => {
    const res = await fetch('/api/orders', {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
    })
    return res.json()
  })
  const blocking = new Set(['pending', 'confirmed', 'paid'])
  const taken = (orders.data || [])
    .filter(o => Number(o.pet_id_wsh) === 109 && blocking.has(String(o.status_wsh)))
    .map(o => ({
      start: new Date(o.start_date_wsh + 'T00:00:00').getTime(),
      end: new Date(o.end_date_wsh + 'T00:00:00').getTime(),
    }))
  // 预约窗口 90 天（后端 booking.max-booking-days 默认 91，含首尾）
  for (let n = 1; n <= 90; n++) {
    const start = new Date(isoDate(n) + 'T00:00:00').getTime()
    const end = new Date(isoDate(n + 1) + 'T00:00:00').getTime()
    const overlaps = taken.some(w => start < w.end && end > w.start)
    if (!overlaps) return { startDate: isoDate(n), endDate: isoDate(n + 1) }
  }
  throw new Error('近 90 天内无可用预约窗口')
}

async function login(page) {
  await page.goto(`${BASE}/login`)
  await page.locator('#login-username').fill('owner')
  await page.locator('#login-password').fill('pet123456')
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await page.waitForURL('**/dashboard')
}

test.describe('关店商家未来预约（浏览器端）', () => {
  test('休息中且开放未来预约的商家可预约到店并进入支付中心', async ({ page }) => {
    await login(page)

    await page.goto(`${BASE}/merchants/104`)
    await page.getByText('Test Pet Shop').first().waitFor()

    const bookButton = page.locator('.md-service-action button').first()
    await expect(bookButton).toBeEnabled()
    await expect(bookButton).toHaveText('休息中·可预约')
    const storeAddress = await page.getByText('地址', { exact: true }).locator('+ dd').innerText()
    expect(storeAddress).not.toBe('地址待补充')
    await bookButton.click()

    // 打开预约后页面会移除一次性的 book 参数。
    await page.waitForURL(/\/services\/\d+(\?book=1)?$/)
    const dialog = page.locator('.order-create-dialog')
    await expect(dialog).toBeVisible()
    await dialog.getByRole('combobox', { name: '宠物' }).selectOption('109')
    const address = dialog.getByTestId('delivery-address')
    await expect(address).toHaveValue(storeAddress)
    await expect(address).not.toBeEditable()

    const { startDate, endDate } = await freeBookingWindow(page)
    await dialog.locator('input[type="date"]').fill(startDate)
    await dialog.getByRole('combobox', { name: /送达时间|开始时间/ }).selectOption({ index: 1 })
    if (await dialog.getByTestId('nights-input').count()) {
      await expect(dialog.getByTestId('checkout-date')).toHaveValue(endDate)
      await dialog.getByRole('combobox', { name: '接回时间' }).selectOption({ index: 1 })
    }
    await dialog.getByRole('textbox', { name: '联系人' }).fill('Tom')
    await dialog.getByRole('textbox', { name: '联系电话' }).fill('010-0001')
    await expect(dialog.locator('.estimate strong')).toBeVisible()
    const submitted = page.waitForRequest(r => r.method() === 'POST' && r.url().endsWith('/api/orders'))
    await dialog.getByRole('button', { name: '确认下单' }).click()
    const payload = (await submitted).postDataJSON()
    expect(Object.keys(payload).filter(k => /address|latitude|longitude|location_source/.test(k))).toEqual([])

    await expect(dialog).toBeHidden()
    await page.waitForURL(/\/orders\/\d+/)
    await expect(page.getByText(storeAddress, { exact: true })).toBeVisible()
    await expect(page.getByText('010-0001', { exact: true })).toBeVisible()
    await page.getByRole('link', { name: '去支付' }).click()
    const checkout = page.locator('.checkout-card')
    await expect(checkout).toBeVisible()
    if (process.env.E2E_PAYMENT_PIN) {
      await checkout.locator('input').fill(process.env.E2E_PAYMENT_PIN)
      await checkout.getByRole('button', { name: '确认支付' }).click()
      await expect(page.getByText('支付成功', { exact: true })).toBeVisible()
    }
  })

  test('负向：政策关闭(future_booking=0)的商家预约按钮禁用', async ({ page }) => {
    await login(page)

    await page.goto(`${BASE}/merchants/201`)
    await page.getByText('E2E Policy Off Shop').first().waitFor()

    const bookButton = page.locator('.md-service-action button').first()
    await expect(bookButton).toBeDisabled()
  })

  test('对照：营业中商家(future_booking=1)按钮文案为“预约”且可用', async ({ page }) => {
    await login(page)

    await page.goto(`${BASE}/merchants/1`)
    await page.getByText('Happy Pet Store').first().waitFor()

    const bookButton = page.locator('.md-service-action button').first()
    await expect(bookButton).toBeEnabled()
    await expect(bookButton).toHaveText('预约')
  })
})
