import { computed } from 'vue'
import { useAuthStore } from '@/stores/auth'

/** 搬自导出稿 api/session.ts：登录态、昵称、角色，统一从项目自己的 auth store 读。 */
export function useSession() {
  const auth = useAuthStore()
  return computed(() => {
    const user = auth.user || {}
    return {
      signedIn: auth.isLoggedIn,
      nickname: user.nickname_wsh || user.username_wsh || '已登录',
      roles: (user.roles_wsh || []).map((role) => String(role).replace('ROLE_', '')),
    }
  })
}
