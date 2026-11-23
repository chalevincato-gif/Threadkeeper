import type { EventKind, ScheduleEvent } from '@/objects/schedule/ScheduleEvent'
import { datePlus, localParts } from '../functions/time'
export interface EventFormData { title: string; kind: EventKind; zoneId: string; mode: 'once' | 'weekly'; date: string; endDate: string; start: string; end: string; overnight: boolean; weekday: number; validFrom: string; validUntil: string }
export function blank(date: string, zone: string): EventFormData { return { title: '', kind: 'personal', zoneId: zone, mode: 'once', date, endDate: date, start: '09:00', end: '10:00', overnight: false, weekday: 1, validFrom: date, validUntil: '' } }
export function editing(event: ScheduleEvent): EventFormData {
  const r = event.recurrence
  if ('Weekly' in r) return { ...blank(r.Weekly.validFrom, event.zoneId), title: event.title, kind: event.kind, mode: 'weekly', ...r.Weekly, start: r.Weekly.start.slice(0,5), end: r.Weekly.end.slice(0,5), overnight: r.Weekly.endsNextDay, validUntil: r.Weekly.validUntil ?? '' }
  const start = localParts(r.Once.start,event.zoneId), end = localParts(r.Once.end,event.zoneId)
  return { ...blank(start.slice(0,10),event.zoneId), title:event.title, kind:event.kind, endDate:end.slice(0,10), start:start.slice(11,16), end:end.slice(11,16), overnight:datePlus(start.slice(0,10),1)===end.slice(0,10) }
}
