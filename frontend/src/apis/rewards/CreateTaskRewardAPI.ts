import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView, RewardChoiceInput } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export type CreateTaskRewardResponse = { reward: RewardMilestoneView }
export class CreateTaskRewardAPI extends APIMessage<CreateTaskRewardResponse> {
  readonly milestoneId: RewardMilestoneId
  readonly commitmentId: CommitmentId
  readonly choices: readonly RewardChoiceInput[]
  constructor(milestoneId: RewardMilestoneId, commitmentId: CommitmentId, choices: readonly RewardChoiceInput[]) {
    super()
    this.milestoneId = milestoneId
    this.commitmentId = commitmentId
    this.choices = choices
  }
}
