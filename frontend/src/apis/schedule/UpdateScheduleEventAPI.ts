import { APIMessage } from '@/system/api/APIMessage'
import type { ScheduleEventId } from '@/objects/schedule/ScheduleEventId'
import type { EventKind, Recurrence, ScheduleEvent } from '@/objects/schedule/ScheduleEvent'
export class UpdateScheduleEventAPI extends APIMessage<ScheduleEvent> {
    readonly id: ScheduleEventId
  readonly title: string
  readonly kind: EventKind
  readonly zoneId: string
  readonly recurrence: Recurrence
  constructor(id: ScheduleEventId, title: string, kind: EventKind, zoneId: string, recurrence: Recurrence) { super(); this.id = id; this.title = title; this.kind = kind; this.zoneId = zoneId; this.recurrence = recurrence }
}
