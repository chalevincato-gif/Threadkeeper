import type { ScheduleEventId } from './ScheduleEventId'
export type EventKind = 'class' | 'work' | 'appointment' | 'personal'
export type Recurrence = { Once: { start: string; end: string } } | { Weekly: { weekday: number; start: string; end: string; endsNextDay: boolean; validFrom: string; validUntil: string | null } }
export interface ScheduleEvent { id: ScheduleEventId; title: string; kind: EventKind; zoneId: string; recurrence: Recurrence }
export interface TimeInterval { start: string; end: string }
export interface ScheduleOccurrence { eventId: ScheduleEventId; interval: TimeInterval; clipped: TimeInterval; originalDate?: string | null; exception?: 'cancelled' | 'modified' | null }
export interface ScheduleListResponse { events: ScheduleEvent[]; occurrences: ScheduleOccurrence[] }
export interface ScheduleAvailabilityResponse extends ScheduleListResponse { occupied: TimeInterval[]; freeSlots: { interval: TimeInterval }[]; current: { interval: TimeInterval } | null; next: { interval: TimeInterval } | null; availableMinutes: number }

export interface ScheduleException { eventId: ScheduleEventId; originalDate: string; replacement: TimeInterval | null }
