import type { WaitingItemId } from '@/objects/commitments/WaitingItemId'
import { APIMessage } from '@/system/api/APIMessage'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export class UpdateWaitingItemAPI extends APIMessage<WaitingItemRecord> {
  readonly id: WaitingItemId
  readonly personOrOrganization: string
  readonly expectedDescription: string
  readonly requestDate: string
  readonly followUpDate: string

  constructor(id: WaitingItemId, personOrOrganization: string, expectedDescription: string, requestDate: string, followUpDate: string) {
    super()
    this.id = id
    this.personOrOrganization = personOrOrganization
    this.expectedDescription = expectedDescription
    this.requestDate = requestDate
    this.followUpDate = followUpDate
  }
}
