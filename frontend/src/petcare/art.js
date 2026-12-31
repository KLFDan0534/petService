// React 参考稿中的宠物插画，沿用本地同名资源。
const p = (id) => `/photos/${id}.jpg`

export const ART = {
  hero: p('6d3e90b6-8551-4228-b5e8-dbe8ed8c192c'),
  home: p('6c2444b2-f99a-4181-99cc-5704f19e9293'),
  empty: p('672d2548-8825-43af-b38a-e6175a8b23e9'),
  error: p('e7135ad9-f3a1-4daa-a0b8-22187064caf5'),
  helper: p('e0ed4a4e-e478-49cc-ab08-a3abd6571309'),
}

const species = new Map([
  ['dog', p('de190703-8be3-4d53-856c-3a68f21fd692')],
  ['cat', p('3f63c5d6-be2c-4acd-bdc2-10698e5138fe')],
])

export function petPhoto(type) {
  return species.get(String(type).trim().toLowerCase()) || p('782f37cb-9a5a-42e0-968d-bf45238091a3')
}
