const storageKey = 'voice-action-log-v1'
const toolNames = new Set(['ui_snapshot', 'ui_find', 'ui_click', 'ui_type', 'ui_scroll', 'ui_navigate', 'ui_navigate_pages', 'ui_back', 'ui_close_dialog', 'ui_undo', 'ui_confirm'])

export function createVoiceTrace(socket) {
  let entries = []
  try {
    const saved = JSON.parse(sessionStorage.getItem(storageKey) || '[]')
    if (Array.isArray(saved)) entries = saved.slice(-200)
  } catch {}

  function record(turn, event, tool = '', elapsed = 0, count = 0) {
    const data = { event_wsh: event, tool_wsh: toolNames.has(tool) ? tool : '', turn_wsh: turn,
      elapsed_ms_wsh: Math.round(elapsed), count_wsh: count }
    entries.push({ time_wsh: new Date().toISOString(), ...data })
    if (entries.length > 200) entries.shift()
    try { sessionStorage.setItem(storageKey, JSON.stringify(entries)) } catch {}
    try {
      const connection = socket()
      if (connection?.readyState === 1) connection.send(JSON.stringify({ type: 'voice_trace', ...data }))
    } catch {}
  }

  function download() {
    const file = new Blob([JSON.stringify(entries, null, 2)], { type: 'application/json' })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(file)
    link.download = `voice-actions-${Date.now()}.json`
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 1000)
  }

  function clear() {
    entries = []
    try { sessionStorage.removeItem(storageKey) } catch {}
  }
  return { record, download, clear }
}
