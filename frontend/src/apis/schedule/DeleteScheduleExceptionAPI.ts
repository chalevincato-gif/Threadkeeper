import { APIMessage } from '@/system/api/APIMessage'
import type { ScheduleEventId } from '@/objects/schedule/ScheduleEventId'
import type { ScheduleException } from '@/objects/schedule/ScheduleEvent'
export class DeleteScheduleExceptionAPI extends APIMessage<ScheduleException> {
 readonly eventId: ScheduleEventId
 readonly originalDate: string
 constructor(eventId: ScheduleEventId, originalDate: string) { super();this.eventId=eventId;this.originalDate=originalDate }
}
