import { APIMessage } from '@/system/api/APIMessage'
import type { TimelineResponse } from '@/objects/commitments/apiTypes/TimelineResponse'

export class GetTimelineAPI extends APIMessage<TimelineResponse> {}
