import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PopupNotice from '@/components/common/PopupNotice.vue'
import { useAuthStore } from '@/stores/auth'
import { dismissPopup, getActiveNotices, getPopupNotices } from '@/api/notice'

vi.mock('@/api/notice', () => ({
  getActiveNotices: vi.fn(),
  getPopupNotices: vi.fn(),
  dismissPopup: vi.fn(),
}))

// 弹窗公告只给登录用户：游客不请求也不弹窗，登录后走带身份的接口
describe('PopupNotice.vue', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
    setActivePinia(createPinia())
  })

  // 游客不请求任何公告接口，也不弹窗
  it('does not request notices or show popups for guests', async () => {
    getActiveNotices.mockResolvedValue({
      code: 200,
      data: [
        notice(1, 'First popup', 'notice', 'popup'),
        notice(2, 'Banner popup', 'banner', 'popup'),
        notice(3, 'Notification only', 'notice', 'notification'),
        notice(4, 'Second popup', 'notice', 'popup,notification'),
      ],
    })

    const wrapper = mount(PopupNotice)
    await flushPromises()

    expect(getActiveNotices).not.toHaveBeenCalled()
    expect(getPopupNotices).not.toHaveBeenCalled()
    expect(wrapper.find('.app-dialog').exists()).toBe(false)
  })

  // 登录之后换成另一个接口，关弹窗也要通知后端，不然下次进来还会再弹
  it('loads logged-in popup notices and dismisses them through the popup API', async () => {
    const authStore = useAuthStore()
    authStore.token = 'token'
    getPopupNotices.mockResolvedValue({ code: 200, data: [notice(9, 'Private popup', 'notice', 'popup')] })
    dismissPopup.mockResolvedValue({ code: 200 })

    const wrapper = mount(PopupNotice)
    await flushPromises()

    expect(getPopupNotices).toHaveBeenCalledTimes(1)
    expect(getActiveNotices).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('Private popup')

    await wrapper.find('.app-dialog__close').trigger('click')
    await flushPromises()

    expect(dismissPopup).toHaveBeenCalledWith(9)
    expect(wrapper.find('.app-dialog').exists()).toBe(false)
  })
})

function notice(id, title, type, deliveryType) {
  return {
    id_wsh: id,
    title_wsh: title,
    content_wsh: `${title} content`,
    type_wsh: type,
    delivery_type_wsh: deliveryType,
  }
}
