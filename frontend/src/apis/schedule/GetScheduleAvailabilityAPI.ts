import { APIMessage } from '@/system/api/APIMessage'
import type { TimeInterval, ScheduleAvailabilityResponse } from '@/objects/schedule/ScheduleEvent'
export class GetScheduleAvailabilityAPI extends APIMessage<ScheduleAvailabilityResponse> {
    readonly window: TimeInterval
  readonly zoneId: string
  readonly now: string
  constructor(window: TimeInterval, zoneId: string, now: string) { super(); this.window = window; this.zoneId = zoneId; this.now = now }
}
