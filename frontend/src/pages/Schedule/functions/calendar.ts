import type { ScheduleEvent, ScheduleOccurrence, ScheduleListResponse } from '@/objects/schedule/ScheduleEvent'
import { datePlus, localInstant, monday } from './time'

export type CalendarView = 'day' | 'week' | 'month'
export function calendarDates(date: string, view: CalendarView): string[] {
  const start = view === 'day' ? date : view === 'week' ? monday(date) : monday(`${date.slice(0, 7)}-01`)
  return Array.from({ length: view === 'day' ? 1 : view === 'week' ? 7 : 42 }, (_, i) => datePlus(start, i))
}
export function moveDate(date: string, view: CalendarView, direction: number): string {
  if (view !== 'month') return datePlus(date, direction * (view === 'week' ? 7 : 1))
  const value = new Date(`${date.slice(0, 7)}-01T12:00:00Z`)
  return new Date(Date.UTC(value.getUTCFullYear(), value.getUTCMonth() + direction, 1, 12)).toISOString().slice(0, 10)
}
// Each request stays under ScheduleEngine's 31-day limit, including DST changes.
export function queryWindows(dates: string[], zone: string) {
  return Array.from({ length: Math.ceil(dates.length / 14) }, (_, i) => ({
    start: localInstant(`${dates[i * 14]}T00:00`, zone),
    end: localInstant(`${datePlus(dates[Math.min(i * 14 + 13, dates.length - 1)], 1)}T00:00`, zone),
  }))
}
export function mergeCalendar(results: ScheduleListResponse[]): ScheduleListResponse {
  return {
    events: results.flatMap(r => r.events).filter((e, i, all) => all.findIndex(other => other.id === e.id) === i),
    occurrences: results.flatMap(r => r.occurrences).filter((o, i, all) => all.findIndex(other => occurrenceKey(other) === occurrenceKey(o)) === i),
  }
}
export function occurrenceKey(o: ScheduleOccurrence): string {
  return `${o.eventId}:${o.originalDate ?? ''}:${o.interval.start}:${o.interval.end}:${o.exception ?? ''}`
}
export function dayBounds(date: string, zone: string) {
  return { start: Date.parse(localInstant(`${date}T00:00`, zone)), end: Date.parse(localInstant(`${datePlus(date, 1)}T00:00`, zone)) }
}
export function dayOccurrences(list: ScheduleListResponse, date: string, zone: string) {
  const bounds = dayBounds(date, zone)
  return list.occurrences.filter(o => Date.parse(o.interval.start) < bounds.end && Date.parse(o.interval.end) > bounds.start)
    .map(o => ({ occurrence: o, event: list.events.find(e => e.id === o.eventId)! }))
    .filter(item => !!item.event)
    .sort((a, b) => Date.parse(a.occurrence.interval.start) - Date.parse(b.occurrence.interval.start))
}
export interface CalendarBlock { occurrence: ScheduleOccurrence; event: ScheduleEvent; top: number; height: number; lane: number; lanes: number }
// Render server-expanded instants; elapsed minutes retain overnight and DST durations.
export function calendarBlocks(list: ScheduleListResponse, date: string, zone: string): CalendarBlock[] {
  const { start, end } = dayBounds(date, zone)
  const items = dayOccurrences(list, date, zone).map(item => ({ ...item,
    top: (Math.max(start, Date.parse(item.occurrence.interval.start)) - start) / 60000,
    height: (Math.min(end, Date.parse(item.occurrence.interval.end)) - Math.max(start, Date.parse(item.occurrence.interval.start))) / 60000,
  }))
  const placed = items.reduce<CalendarBlock[]>((acc, item) => {
    const occupied = acc.filter(b => b.top + Math.max(b.height, 22) > item.top).map(b => b.lane)
    const lane = Array.from({ length: acc.length + 1 }, (_, i) => i).find(i => !occupied.includes(i)) ?? 0
    return [...acc, { ...item, lane, lanes: 1 }]
  }, [])
  // Share a lane count across a connected overlap group, including chained overlaps.
  const groups = placed.reduce<CalendarBlock[][]>((acc, block) => {
    const last = acc.at(-1)
    return last && last.some(b => b.top + Math.max(b.height, 22) > block.top)
      ? [...acc.slice(0, -1), [...last, block]] : [...acc, [block]]
  }, [])
  return groups.flatMap(group => group.map(block => ({ ...block, lanes: Math.max(...group.map(b => b.lane)) + 1 })))
}
export const categoryClasses = {
  class: 'border-info/50 bg-info-soft text-info',
  work: 'border-clay/50 bg-clay-soft text-clay',
  appointment: 'border-honey/50 bg-honey-soft text-honey',
  personal: 'border-sage/50 bg-sage-soft text-sage',
} as const
