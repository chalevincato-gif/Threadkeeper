import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { DeleteCommitmentResponse } from '@/objects/commitments/apiTypes/DeleteCommitmentResponse'

export class DeleteCommitmentAPI extends APIMessage<DeleteCommitmentResponse> {
  readonly id: CommitmentId

  constructor(id: CommitmentId) {
    super()
    this.id = id
  }
}
