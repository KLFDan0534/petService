import { mount } from '@vue/test-utils'
import AppDialog from '@/components/common/AppDialog.vue'
import PaginationBar from '@/components/common/PaginationBar.vue'

describe('AppDialog.vue', () => {
  it('connects the title, closes on Escape and exposes modal semantics', async () => {
    const wrapper = mount(AppDialog, {
      attachTo: document.body,
      props: {
        visible: true,
        title: '编辑资料',
        description: '修改后会立即保存。',
      },
      slots: {
        default: '<label>名称<input autofocus /></label>',
        footer: '<button type="button">保存</button>',
      },
    })

    const dialog = wrapper.get('[role="dialog"]')
    expect(dialog.attributes('aria-modal')).toBe('true')
    expect(dialog.attributes('aria-labelledby')).toBe(wrapper.get('h2').attributes('id'))
    expect(dialog.attributes('aria-describedby')).toBe(wrapper.get('p').attributes('id'))

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))
    await wrapper.vm.$nextTick()
    expect(wrapper.emitted('close')).toHaveLength(1)
    wrapper.unmount()
  })
})

describe('PaginationBar.vue', () => {
  it('hides pagination for a single page and emits valid page changes', async () => {
    const single = mount(PaginationBar, {
      props: { page: 1, pageSize: 20, total: 12 },
    })
    expect(single.find('nav').exists()).toBe(false)

    const wrapper = mount(PaginationBar, {
      props: { page: 2, pageSize: 20, total: 65 },
    })
    const next = wrapper.get('button[aria-label="下一页"]')
    await next.trigger('click')
    expect(wrapper.emitted('update:page')?.at(-1)).toEqual([3])

    await wrapper.get('select').setValue('50')
    expect(wrapper.emitted('update:pageSize')?.at(-1)).toEqual([50])
    expect(wrapper.emitted('update:page')?.at(-1)).toEqual([1])
  })

  it('returns to the valid last page when the total shrinks', async () => {
    const wrapper = mount(PaginationBar, {
      props: { page: 4, pageSize: 20, total: 100 },
    })
    await wrapper.setProps({ total: 25 })
    expect(wrapper.emitted('update:page')?.at(-1)).toEqual([2])
  })
})
