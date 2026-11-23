import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export type GetTaskRewardResponse = { reward: RewardMilestoneView | null }
export class GetTaskRewardAPI extends APIMessage<GetTaskRewardResponse> {
  readonly commitmentId: CommitmentId
  constructor(commitmentId: CommitmentId) {
    super()
    this.commitmentId = commitmentId
  }
}
