export interface WorkingWindow { zone: string; start: string; end: string }
export interface PlanningPreferences extends WorkingWindow { focusMinutes: number; minimumMinutes: number }
export const defaultPlanningPreferences: PlanningPreferences = { zone: 'Asia/Shanghai', start: '08:00', end: '22:00', focusMinutes: 15, minimumMinutes: 5 }
export function validPlanningPreferences(value: PlanningPreferences): boolean {
 const time = /^([01]\d|2[0-3]):[0-5]\d$/
 try {
  if(!/^[A-Za-z][A-Za-z0-9_+\-/]*$/.test(value.zone)) return false
  new Intl.DateTimeFormat('en', {timeZone:value.zone}).format(0)
  return time.test(value.start) && time.test(value.end) && value.end > value.start &&
   Number.isInteger(value.focusMinutes) && value.focusMinutes >= 1 && value.focusMinutes <= 120 &&
   Number.isInteger(value.minimumMinutes) && value.minimumMinutes >= 1 && value.minimumMinutes <= value.focusMinutes
 } catch { return false }
}
export function loadPlanningPreferences(): PlanningPreferences {
 try {
  const value = {
   zone: localStorage.getItem('threadkeeper.schedule.zone') ?? defaultPlanningPreferences.zone,
   start: localStorage.getItem('threadkeeper.schedule.start') ?? defaultPlanningPreferences.start,
   end: localStorage.getItem('threadkeeper.schedule.end') ?? defaultPlanningPreferences.end,
   focusMinutes: Number(localStorage.getItem('threadkeeper.planning.focusMinutes') ?? 15),
   minimumMinutes: Number(localStorage.getItem('threadkeeper.planning.minimumMinutes') ?? 5),
  }
  return validPlanningPreferences(value) ? value : defaultPlanningPreferences
 } catch { return defaultPlanningPreferences }
}
export function loadWorkingWindow(): WorkingWindow {
 const {zone,start,end}=loadPlanningPreferences()
 return {zone,start,end}
}
export function savePlanningPreferences(value: PlanningPreferences): void {
 if(!validPlanningPreferences(value)) throw new Error('Invalid planning preferences')
 localStorage.setItem('threadkeeper.schedule.zone',value.zone)
 localStorage.setItem('threadkeeper.schedule.start',value.start)
 localStorage.setItem('threadkeeper.schedule.end',value.end)
 localStorage.setItem('threadkeeper.planning.focusMinutes',String(value.focusMinutes))
 localStorage.setItem('threadkeeper.planning.minimumMinutes',String(value.minimumMinutes))
 window.dispatchEvent(new Event('threadkeeper-preferences'))
}
export function saveWorkingWindow(value: WorkingWindow): void {
 const next={...loadPlanningPreferences(),...value}
 if(validPlanningPreferences(next)) {
  try { savePlanningPreferences(next) } catch { /* Keep the page usable when browser storage is unavailable. */ }
 }
}
