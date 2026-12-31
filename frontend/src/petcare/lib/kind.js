/** 服务类型或分类编码 → 五类之一；BOARDING_VIP 这类写法也认得。搬自导出稿 lib/kind.ts。 */
const KINDS = ['boarding', 'grooming', 'walk', 'training', 'medical']

export function kindOf(code) {
  const raw = String(code || '').toLowerCase()
  return KINDS.find((kind) => raw.startsWith(kind)) || 'boarding'
}

/** 每类服务固定一块颜色。 */
export const KIND_TINT = {
  boarding: 'bg-sun',
  grooming: 'bg-blush',
  walk: 'bg-leaf',
  training: 'bg-sky',
  medical: 'bg-clay',
}
