import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentDetailResponse } from '@/objects/commitments/apiTypes/CommitmentDetailResponse'

export class GetCommitmentDetailAPI extends APIMessage<CommitmentDetailResponse> {
  readonly id: CommitmentId

  constructor(id: CommitmentId) {
    super()
    this.id = id
  }
}
