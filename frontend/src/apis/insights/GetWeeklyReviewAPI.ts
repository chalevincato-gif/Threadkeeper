import { APIMessage } from '@/system/api/APIMessage'
import type { WeeklyReviewResponse } from '@/objects/insights/apiTypes/WeeklyReviewResponse'

import { loadWorkingWindow } from '@/system/time/WorkingWindow'

export class GetWeeklyReviewAPI extends APIMessage<WeeklyReviewResponse> {
 readonly zoneId = loadWorkingWindow().zone
}
