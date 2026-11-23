import { APIMessage } from '@/system/api/APIMessage'
import type { DashboardResponse } from '@/objects/commitments/apiTypes/DashboardResponse'

export class GetDashboardAPI extends APIMessage<DashboardResponse> {}
