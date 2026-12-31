import { describe, it, expect } from 'vitest'
import { haversineMeters, isValidCoordinate } from '@/utils/geo'

describe('geo utils', () => {
  it('门店坐标必须完整且不越界，数字零是有效值', () => {
    expect(isValidCoordinate(null, null)).toBe(false)
    expect(isValidCoordinate('  ', 120)).toBe(false)
    expect(isValidCoordinate(31, '')).toBe(false)
    expect(isValidCoordinate(91, 0)).toBe(false)
    expect(isValidCoordinate(-30, -181)).toBe(false)
    expect(isValidCoordinate('0', 0)).toBe(true)
  })

  // 0.01 度纬度大约 1.1 公里，给个区间就够了，不卡死具体数字
  it('haversineMeters: 纬度每 0.01 度约为 1.1 公里', () => {
    const meters = haversineMeters(31.23, 121.47, 31.24, 121.47)
    expect(meters).toBeGreaterThan(1000)
    expect(meters).toBeLessThan(1200)
  })

  it('haversineMeters: 相同坐标距离为 0', () => {
    expect(haversineMeters(31.23, 121.47, 31.23, 121.47)).toBe(0)
  })
})
