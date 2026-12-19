import { test, expect } from '@playwright/test'

const BASE = 'http://localhost:5173'

async function login(page, username, password) {
  await page.goto(`${BASE}/login`)
  await page.getByPlaceholder('请输入用户名').fill(username)
  await page.getByPlaceholder('请输入密码').fill(password)
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await page.waitForURL(url => !url.pathname.includes('/login'))
}

// F-SUP 客服体系（智能客服 / 投诉选择对象）
test.describe('客服体系浏览器契约', () => {
  test('F-SUP-001: 智能客服输入“转人工”触发人工转接面板', async ({ page }) => {
    await login(page, 'owner', 'pet123456')
    await page.goto(`${BASE}/ai/chat`)
    await page.locator('.ai-chat-page').waitFor()

    await page.getByPlaceholder('请输入您的问题，例如：退款规则是什么？').fill('我要转人工')
    await page.getByRole('button', { name: '发送', exact: true }).click()

    await expect(page.locator('.handoff-panel')).toBeVisible()
    await expect(page.getByRole('button', { name: '转人工客服' })).toBeVisible()
  })

  test('F-SUP-002: 投诉表单用“选择对象”替代手填 ID', async ({ page }) => {
    await login(page, 'owner', 'pet123456')
    await page.goto(`${BASE}/complaints`)
    await page.locator('.complaints-page, .page-container').first().waitFor()

    await page.getByRole('button', { name: '+ 提交投诉' }).click()

    // 表单通过下拉选择对象，而非手填 ID
    await expect(page.getByText('投诉对象')).toBeVisible()
    await expect(page.locator('.modal select').first()).toBeVisible()
    // 页面任何位置都不应出现要求用户输入 ID 的输入框
    await expect(page.locator('input[placeholder*="ID" i]')).toHaveCount(0)
    await expect(page.getByText(/请输入.*ID/i)).toHaveCount(0)
  })
})
