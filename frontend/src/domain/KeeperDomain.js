import * as keeperService from '@/services/keeperService'

// 拉看护者资料，回来合成一个对象
export async function getFullProfile(id, mine = false) {
  // 本人接口已经带有资质和完成单数，避免重复查询公开详情。
  const current = mine ? await keeperService.getMy() : null
  if (mine && !current?.id_wsh) return null
  if (mine) id = current.id_wsh
  const keeper = current || await keeperService.getById(id)

  return {
    keeper,
    qualifications: keeper.qualifications_wsh || [],
  }
}
