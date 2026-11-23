import { useMemo, useSyncExternalStore } from 'react'
import { loadPlanningPreferences } from './WorkingWindow'
import type { PlanningPreferences } from './WorkingWindow'
function subscribe(update: () => void) {
 window.addEventListener('storage',update)
 window.addEventListener('threadkeeper-preferences',update)
 return ()=>{window.removeEventListener('storage',update);window.removeEventListener('threadkeeper-preferences',update)}
}
const snapshot=()=>JSON.stringify(loadPlanningPreferences())
export function usePlanningPreferences(): PlanningPreferences {
 const value=useSyncExternalStore(subscribe,snapshot)
 return useMemo(()=>JSON.parse(value) as PlanningPreferences,[value])
}
