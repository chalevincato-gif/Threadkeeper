import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'

export class SavePlanBAPI extends APIMessage<CommitmentRecord> {
  readonly id: CommitmentId
  readonly planB: string

  constructor(id: CommitmentId, planB: string) {
    super()
    this.id = id
    this.planB = planB
  }
}
