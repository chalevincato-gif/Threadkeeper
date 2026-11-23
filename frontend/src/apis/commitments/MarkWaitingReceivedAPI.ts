import type { WaitingItemId } from '@/objects/commitments/WaitingItemId'
import { APIMessage } from '@/system/api/APIMessage'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export class MarkWaitingReceivedAPI extends APIMessage<WaitingItemRecord> {
  readonly id: WaitingItemId

  constructor(id: WaitingItemId) {
    super()
    this.id = id
  }
}
