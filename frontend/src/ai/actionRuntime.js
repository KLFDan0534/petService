export async function waitFor(check, active, limit = 4200, interval = 40) {
  const deadline = performance.now() + limit
  while (active()) {
    const value = check()
    if (value) return value
    const remaining = deadline - performance.now()
    if (remaining <= 0) break
    await new Promise(resolve => setTimeout(resolve, Math.min(interval, remaining)))
  }
  return null
}

export function canInteract(element, scope) {
  if (!element?.isConnected || (scope && !scope.contains(element))) return false
  if (element.closest('[inert], [hidden], [aria-hidden="true"], [aria-disabled="true"], [data-ai-ignore]')) return false
  if (element.matches(':disabled') || element.getAttribute('aria-busy') === 'true') return false
  const style = getComputedStyle(element)
  if (style.pointerEvents === 'none' || style.display === 'none' || style.visibility === 'hidden') return false
  const rect = element.getBoundingClientRect()
  if (!rect.width || !rect.height) return false
  if (!document.elementFromPoint) return true
  const hit = document.elementFromPoint(rect.left + rect.width / 2, rect.top + rect.height / 2)
  return hit && element.contains(hit)
}

export async function readyTarget(locate, active, scope, limit = 1200) {
  let previous
  return waitFor(() => {
    const target = locate()
    if (!target) return null
    if (target !== previous) {
      target.scrollIntoView?.({ block: 'center', behavior: 'instant' })
      previous = target
    }
    return canInteract(target, scope()) ? target : null
  }, active, limit)
}
