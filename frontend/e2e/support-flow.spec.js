import { test, expect } from '@playwright/test'

async function login(page, username, password) {
  await page.goto('/login')
  await page.locator('#login-username').fill(username)
  await page.locator('#login-password').fill(password)
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await page.waitForURL(url => !url.pathname.includes('/login'))
}

test.beforeEach(async ({ page }) => {
  await login(page, 'owner', 'pet123456')
})

test('照护助手只提供对话，不提供工单转接', async ({ page }) => {
  await page.goto('/ai/chat')
  await expect(page.getByLabel('输入问题')).toBeVisible()
  await expect(page.getByRole('button', { name: /转人工|提交工单/ })).toHaveCount(0)
})

test('投诉入口按本人订单选择对象，缺少照片不能提交', async ({ page }) => {
  await page.goto('/complaints')
  await page.getByRole('button', { name: '发起投诉' }).click()
  const form = page.getByRole('dialog')
  await expect(form.getByText(/举报对象|提交问题|紧急程度|选择门店|订单申诉/)).toHaveCount(0)
  const order = form.getByLabel('关联订单')
  await expect(order).toBeEnabled()
  await order.selectOption({ index: 1 })
  await expect(form.getByLabel('投诉对象')).toHaveValue('service')
  await form.getByLabel('投诉说明').fill('请平台核实本次服务')
  await expect(form.getByLabel(/照片证据/)).toBeVisible()
  await expect(form.getByRole('button', { name: '提交投诉' })).toBeDisabled()
})
