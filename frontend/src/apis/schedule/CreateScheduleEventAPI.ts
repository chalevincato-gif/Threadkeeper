import { APIMessage } from '@/system/api/APIMessage'
import type { EventKind, Recurrence, ScheduleEvent } from '@/objects/schedule/ScheduleEvent'
export class CreateScheduleEventAPI extends APIMessage<ScheduleEvent> {
    readonly title: string
  readonly kind: EventKind
  readonly zoneId: string
  readonly recurrence: Recurrence
  constructor(title: string, kind: EventKind, zoneId: string, recurrence: Recurrence) { super(); this.title = title; this.kind = kind; this.zoneId = zoneId; this.recurrence = recurrence }
}
