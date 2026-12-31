import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mockKeeper } from '@/services/__tests__/mockData'

vi.mock('@/services/keeperService', () => ({
  getMy: vi.fn(),
  getById: vi.fn(),
}))

import * as KeeperDomain from '@/domain/KeeperDomain'
import * as keeperService from '@/services/keeperService'

describe('KeeperDomain', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('getFullProfile', () => {
    it('本人档案保留完成单数和资质，无需再请求公开详情', async () => {
      keeperService.getMy.mockResolvedValue({ ...mockKeeper, id_wsh: 10, completed_orders_wsh: 8 })
      const profile = await KeeperDomain.getFullProfile(null, true)
      expect(profile.keeper.completed_orders_wsh).toBe(8)
      expect(profile.qualifications).toEqual(mockKeeper.qualifications_wsh)
      expect(keeperService.getById).not.toHaveBeenCalled()
    })

    it('merges keeper profile', async () => {
      keeperService.getById.mockResolvedValue(mockKeeper)

      const profile = await KeeperDomain.getFullProfile(10)

      expect(profile.keeper).toEqual(mockKeeper)
      expect(profile.qualifications).toEqual(mockKeeper.qualifications_wsh)
    })

    it('qualifications defaults to empty array when missing', async () => {
      keeperService.getById.mockResolvedValue({ ...mockKeeper, qualifications_wsh: undefined })

      const profile = await KeeperDomain.getFullProfile(10)
      expect(profile.qualifications).toEqual([])
    })
  })
})
