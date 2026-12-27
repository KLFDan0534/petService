import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import Profile from '@/views/user/Profile.vue'
import { useAuthStore } from '@/stores/auth'

const mocks = vi.hoisted(() => ({
  getCurrentUser: vi.fn(),
  updateCurrentUser: vi.fn(),
  deleteCurrentUser: vi.fn(),
  getUserStatistics: vi.fn(),
  uploadFileToDirectory: vi.fn(),
  getMyWallet: vi.fn(),
  rechargeWallet: vi.fn(),
  getOrders: vi.fn(),
  getMyMembership: vi.fn(),
  getFavoritePage: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() }),
}))

vi.mock('@/api/auth', () => ({
  getCurrentUser: mocks.getCurrentUser,
  updateCurrentUser: mocks.updateCurrentUser,
  deleteCurrentUser: mocks.deleteCurrentUser,
}))

vi.mock('@/api/statistics', () => ({
  getUserStatistics: mocks.getUserStatistics,
}))

vi.mock('@/api/file', () => ({
  uploadFileToDirectory: mocks.uploadFileToDirectory,
}))

vi.mock('@/api/wallet', () => ({
  getMyWallet: mocks.getMyWallet,
  rechargeWallet: mocks.rechargeWallet,
}))

vi.mock('@/api/order', () => ({
  getOrders: mocks.getOrders,
}))

vi.mock('@/api/membership', () => ({
  getMyMembership: mocks.getMyMembership,
}))

vi.mock('@/services/favoriteService', () => ({
  getPage: mocks.getFavoritePage,
}))

const currentUser = {
  id_wsh: 1,
  username_wsh: 'owner',
  nickname_wsh: '宠物主人',
  avatar_wsh: '',
  roles_wsh: ['OWNER'],
}

function mountProfile() {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore()
  authStore.token = 'test-token'
  authStore.user = { ...currentUser }
  return mount(Profile, {
    global: {
      plugins: [pinia],
      stubs: {
        AppIcon: true,
        MemberPill: true,
        RouterLink: RouterLinkStub,
        'el-icon': { template: '<span><slot /></span>' },
      },
    },
  })
}

function findButton(wrapper, text) {
  return wrapper.findAll('button').find(button => button.text().includes(text))
}

describe('Profile account mutations', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    mocks.getCurrentUser.mockResolvedValue({ code: 200, data: { ...currentUser } })
    mocks.updateCurrentUser.mockImplementation(async payload => ({
      code: 200,
      data: { ...currentUser, ...payload },
    }))
    mocks.getUserStatistics.mockResolvedValue({ code: 200, data: {} })
    mocks.getMyWallet.mockResolvedValue({ code: 200, data: { balance_wsh: 20, frozen_amount_wsh: 0 } })
    mocks.getOrders.mockResolvedValue({ code: 200, data: [] })
    mocks.getMyMembership.mockResolvedValue({ code: 200, data: null })
    mocks.getFavoritePage.mockResolvedValue({ total: 0, list: [] })
  })

  it('prevents a second recharge while the first request is still pending', async () => {
    let finishRecharge
    mocks.rechargeWallet.mockReturnValue(new Promise(resolve => { finishRecharge = resolve }))
    const wrapper = mountProfile()
    await flushPromises()

    await findButton(wrapper, '充值').trigger('click')
    await wrapper.get('#dlg-recharge-amount').setValue('10')
    const confirm = findButton(wrapper, '确认充值')

    const firstClick = confirm.trigger('click')
    const secondClick = confirm.trigger('click')
    await Promise.all([firstClick, secondClick])

    expect(mocks.rechargeWallet).toHaveBeenCalledTimes(1)
    expect(confirm.attributes('disabled')).toBeDefined()

    finishRecharge({ code: 200, data: { balance_wsh: 30, frozen_amount_wsh: 0 } })
    await flushPromises()
  })

  it('blocks profile saving during avatar upload and keeps the uploaded avatar', async () => {
    let finishUpload
    mocks.uploadFileToDirectory.mockReturnValue(new Promise(resolve => { finishUpload = resolve }))
    const wrapper = mountProfile()
    await flushPromises()

    await findButton(wrapper, '编辑资料').trigger('click')
    const input = wrapper.get('.ph-avatar-file')
    Object.defineProperty(input.element, 'files', {
      configurable: true,
      value: [new File(['avatar'], 'avatar.png', { type: 'image/png' })],
    })
    await input.trigger('change')

    const save = findButton(wrapper, '保存修改')
    expect(save.attributes('disabled')).toBeDefined()
    await save.trigger('click')
    expect(mocks.updateCurrentUser).not.toHaveBeenCalled()

    finishUpload({ code: 200, data: { url_wsh: '/new-avatar.png' } })
    await flushPromises()

    expect(save.attributes('disabled')).toBeUndefined()
    await save.trigger('click')
    await flushPromises()

    expect(mocks.updateCurrentUser).toHaveBeenNthCalledWith(1, { avatar_wsh: '/new-avatar.png' })
    expect(mocks.updateCurrentUser).toHaveBeenNthCalledWith(2, expect.objectContaining({
      avatar_wsh: '/new-avatar.png',
    }))
  })
})
