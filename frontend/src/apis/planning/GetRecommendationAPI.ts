import { APIMessage } from '@/system/api/APIMessage'
import type { PlanningResponse } from '@/objects/planning/PlanningResponse'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
export class GetRecommendationAPI extends APIMessage<PlanningResponse> {
 readonly zoneId: string
 readonly workingStart: string
 readonly workingEnd: string
 readonly starterMinutes: number
 readonly minimumMinutes: number
 constructor() { super(); const window=loadPlanningPreferences();this.zoneId=window.zone;this.starterMinutes=window.focusMinutes;this.minimumMinutes=window.minimumMinutes;this.workingStart=window.start;this.workingEnd=window.end }
}
