import { APIMessage } from '@/system/api/APIMessage'
import type { TodayResponse } from '@/objects/commitments/apiTypes/TodayResponse'

export class GetTodayAPI extends APIMessage<TodayResponse> {}
