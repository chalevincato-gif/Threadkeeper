import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export class CreateWaitingItemAPI extends APIMessage<WaitingItemRecord> {
  readonly commitmentId: CommitmentId
  readonly personOrOrganization: string
  readonly expectedDescription: string
  readonly requestDate: string
  readonly followUpDate: string

  constructor(input: {
    commitmentId: CommitmentId
    personOrOrganization: string
    expectedDescription: string
    requestDate: string
    followUpDate: string
  }) {
    super()
    this.commitmentId = input.commitmentId
    this.personOrOrganization = input.personOrOrganization
    this.expectedDescription = input.expectedDescription
    this.requestDate = input.requestDate
    this.followUpDate = input.followUpDate
  }
}
