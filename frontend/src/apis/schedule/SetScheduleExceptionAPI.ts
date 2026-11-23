import { APIMessage } from '@/system/api/APIMessage'
import type { ScheduleEventId } from '@/objects/schedule/ScheduleEventId'
import type { TimeInterval, ScheduleException } from '@/objects/schedule/ScheduleEvent'
export class SetScheduleExceptionAPI extends APIMessage<ScheduleException> {
 readonly eventId: ScheduleEventId
 readonly originalDate: string
 readonly replacement: TimeInterval | null
 constructor(eventId: ScheduleEventId, originalDate: string, replacement: TimeInterval | null) { super();this.eventId=eventId;this.originalDate=originalDate;this.replacement=replacement }
}
