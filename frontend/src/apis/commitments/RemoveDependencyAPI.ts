import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { SimpleOkResponse } from '@/objects/commitments/apiTypes/SimpleOkResponse'

export class RemoveDependencyAPI extends APIMessage<SimpleOkResponse> {
  readonly commitmentId: CommitmentId
  readonly blockingCommitmentId: CommitmentId

  constructor(commitmentId: CommitmentId, blockingCommitmentId: CommitmentId) {
    super()
    this.commitmentId = commitmentId
    this.blockingCommitmentId = blockingCommitmentId
  }
}
