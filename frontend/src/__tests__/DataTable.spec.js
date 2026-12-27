import { mount } from '@vue/test-utils'
import DataTable from '@/components/common/DataTable.vue'

describe('DataTable.vue', () => {
  // 单元格内容可能是用户填的，必须当纯文本渲染，不能让它真的变成 img 标签
  it('renders HTML-like strings as text', () => {
    const wrapper = mount(DataTable, {
      props: {
        columns: [{ label: 'Name', key: 'name' }],
        data: [{ name: '<img src=x onerror=alert(1)>' }],
      },
    })

    expect(wrapper.find('img').exists()).toBe(false)
    expect(wrapper.text()).toContain('<img src=x onerror=alert(1)>')
  })

  // 带 badge 的对象走专门的分支画成徽章，同样不走 v-html
  it('renders structured badge cells without v-html', () => {
    const wrapper = mount(DataTable, {
      props: {
        columns: [{ label: 'Status', key: 'status' }],
        data: [{ status: { label: '已完成', badge: 'badge-success' } }],
      },
    })

    const badge = wrapper.find('.badge-success')
    expect(badge.exists()).toBe(true)
    expect(badge.text()).toBe('已完成')
  })

  it('renders loading, error and empty states as separate states', async () => {
    const loading = mount(DataTable, {
      props: {
        columns: [{ label: 'Name', key: 'name' }],
        data: [],
        loading: true,
      },
    })
    expect(loading.findAll('.table-skeleton')).toHaveLength(4)

    const failed = mount(DataTable, {
      props: {
        columns: [{ label: 'Name', key: 'name' }],
        data: [],
        error: '网络不可用',
      },
    })
    expect(failed.text()).toContain('加载失败')
    expect(failed.text()).toContain('网络不可用')
    await failed.get('button').trigger('click')
    expect(failed.emitted('retry')).toHaveLength(1)

    const empty = mount(DataTable, {
      props: {
        columns: [{ label: 'Name', key: 'name' }],
        data: [],
        emptyText: '还没有记录',
        emptyDescription: '完成第一次操作后会显示在这里。',
      },
    })
    expect(empty.text()).toContain('还没有记录')
    expect(empty.text()).toContain('完成第一次操作后会显示在这里。')
  })
})
