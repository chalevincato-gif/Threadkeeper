import { APIMessage } from '@/system/api/APIMessage'
import type { FocusReviewResponse } from '@/objects/insights/apiTypes/FocusReviewResponse'
import { loadWorkingWindow } from '@/system/time/WorkingWindow'
export class GetFocusReviewAPI extends APIMessage<FocusReviewResponse> {
 readonly weekStart: string
 readonly zoneId: string
 readonly workingStart: string
 readonly workingEnd: string
 constructor(weekStart: string, zoneId: string) { super(); this.weekStart = weekStart; this.zoneId = zoneId; const window=loadWorkingWindow();this.workingStart=window.start;this.workingEnd=window.end }
}
