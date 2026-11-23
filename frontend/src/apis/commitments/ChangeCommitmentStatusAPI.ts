import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { CommitmentStatus } from '@/objects/commitments/CommitmentStatus'

export class ChangeCommitmentStatusAPI extends APIMessage<CommitmentRecord> {
  readonly id: CommitmentId
  readonly status: CommitmentStatus

  constructor(id: CommitmentId, status: CommitmentStatus) {
    super()
    this.id = id
    this.status = status
  }
}
