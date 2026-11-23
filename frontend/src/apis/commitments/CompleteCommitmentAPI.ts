import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'

export class CompleteCommitmentAPI extends APIMessage<CommitmentRecord> {
  readonly id: CommitmentId

  constructor(id: CommitmentId) {
    super()
    this.id = id
  }
}
