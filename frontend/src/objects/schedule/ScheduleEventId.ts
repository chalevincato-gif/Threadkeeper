export type ScheduleEventId = string & { readonly __scheduleEventId: unique symbol }
export function toScheduleEventId(value: string): ScheduleEventId { return value as ScheduleEventId }
