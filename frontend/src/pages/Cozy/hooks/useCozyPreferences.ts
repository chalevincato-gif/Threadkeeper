import { useState } from 'react'
import type { CozyPreferences } from '../objects/CozyActivity'
const key = 'threadkeeper.cozy.preferences'
const defaults: CozyPreferences = { breakLength: 120, idleAnimation: false, soundEnabled:false }

function loadPreferences(): CozyPreferences {
  try {
    const value: unknown = JSON.parse(localStorage.getItem(key) ?? 'null')
    if (value && typeof value === 'object' && 'version' in value && (value.version === 1||value.version===2)) {
      const length = 'breakLength' in value ? value.breakLength : null
      return { breakLength: length === 30 || length === 120 || length === 300 || length === 600 ? length : 120,
        idleAnimation: 'idleAnimation' in value && value.idleAnimation === true,
        soundEnabled:value.version===2 && 'soundEnabled' in value && value.soundEnabled===true }
    }
  } catch { /* Storage is optional. Activities remain available without it. */ }
  return defaults
}
export function useCozyPreferences() {
  const [preferences, setPreferences] = useState(loadPreferences)
  const update = (next: CozyPreferences) => {
    setPreferences(next)
    try { localStorage.setItem(key, JSON.stringify({ version: 2, ...next })) } catch { /* Session-only preference. */ }
  }
  return { preferences, update }
}
