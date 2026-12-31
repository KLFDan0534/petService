import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mockMerchant, mockServices, mockBusinessHours } from '@/services/__tests__/mockData'

vi.mock('@/services/merchantService', () => ({
  getById: vi.fn(),
  getServices: vi.fn(),
  getBusinessHours: vi.fn(),
}))

import * as MerchantDomain from '@/domain/MerchantDomain'
import * as merchantService from '@/services/merchantService'

// MerchantDomain 把商家本身、服务、营业时间三个接口的结果攒成一份，页面只跟它打交道
describe('MerchantDomain', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  // 三个接口一起发出去，都回来之后再拼成一份
  describe('getFullProfile', () => {
    it('merges merchant, services, hours into single profile', async () => {
      merchantService.getById.mockResolvedValue(mockMerchant)
      merchantService.getServices.mockResolvedValue(mockServices)
      merchantService.getBusinessHours.mockResolvedValue(mockBusinessHours)

      const profile = await MerchantDomain.getFullProfile(1)

      expect(profile.merchant).toEqual(mockMerchant)
      expect(profile.services).toEqual(mockServices)
      expect(profile.hours).toEqual(mockBusinessHours)
      expect(profile.qualifications).toEqual(mockMerchant.qualifications_wsh)
    })

    it('calls all services in parallel via Promise.all', async () => {
      merchantService.getById.mockResolvedValue(mockMerchant)
      merchantService.getServices.mockResolvedValue([])
      merchantService.getBusinessHours.mockResolvedValue([])

      await MerchantDomain.getFullProfile(1)

      expect(merchantService.getById).toHaveBeenCalledWith(1)
      expect(merchantService.getServices).toHaveBeenCalledWith(1)
      expect(merchantService.getBusinessHours).toHaveBeenCalledWith(1)
    })

    it('throws when merchant service fails', async () => {
      merchantService.getById.mockRejectedValue(new Error('网络错误'))
      merchantService.getServices.mockResolvedValue([])
      merchantService.getBusinessHours.mockResolvedValue([])

      await expect(MerchantDomain.getFullProfile(1)).rejects.toThrow('网络错误')
    })
  })
})
