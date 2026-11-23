import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView, RewardChoiceInput } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
export type EditTaskRewardResponse = { reward: RewardMilestoneView }
export class EditTaskRewardAPI extends APIMessage<EditTaskRewardResponse> {
  readonly milestoneId: RewardMilestoneId
  readonly expectedVersion: number
  readonly choices: readonly RewardChoiceInput[]
  constructor(milestoneId: RewardMilestoneId, expectedVersion: number, choices: readonly RewardChoiceInput[]) {
    super()
    this.milestoneId = milestoneId
    this.expectedVersion = expectedVersion
    this.choices = choices
  }
}
