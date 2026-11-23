import { APIMessage } from '@/system/api/APIMessage'
import type { ScheduleEventId } from '@/objects/schedule/ScheduleEventId'
export class DeleteScheduleEventAPI extends APIMessage<{ id: ScheduleEventId; deleted: boolean }> {
    readonly id: ScheduleEventId
  constructor(id: ScheduleEventId) { super(); this.id = id }
}
