import type { WaitingItemId } from '@/objects/commitments/WaitingItemId'
import { APIMessage } from '@/system/api/APIMessage'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export class RecordFollowUpAPI extends APIMessage<WaitingItemRecord> {
  readonly id: WaitingItemId
  readonly followUpDate: string
  readonly nextFollowUpDate: string

  constructor(id: WaitingItemId, followUpDate: string, nextFollowUpDate: string) {
    super()
    this.id = id
    this.followUpDate = followUpDate
    this.nextFollowUpDate = nextFollowUpDate
  }
}
