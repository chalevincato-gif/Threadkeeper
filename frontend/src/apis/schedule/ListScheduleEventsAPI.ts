import { APIMessage } from '@/system/api/APIMessage'
import type { TimeInterval, ScheduleListResponse } from '@/objects/schedule/ScheduleEvent'
export class ListScheduleEventsAPI extends APIMessage<ScheduleListResponse> {
    readonly window: TimeInterval
  constructor(window: TimeInterval) { super(); this.window = window }
}
