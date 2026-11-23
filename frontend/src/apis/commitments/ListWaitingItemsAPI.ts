import { APIMessage } from '@/system/api/APIMessage'
import type { WaitingItemListResponse } from '@/objects/commitments/apiTypes/WaitingItemListResponse'

export class ListWaitingItemsAPI extends APIMessage<WaitingItemListResponse> {
  readonly pendingOnly: boolean

  constructor(pendingOnly: boolean) {
    super()
    this.pendingOnly = pendingOnly
  }
}
