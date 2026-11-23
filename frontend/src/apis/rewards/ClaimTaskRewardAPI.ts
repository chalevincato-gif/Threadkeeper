import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
import type { RewardChoiceId } from '@/objects/rewards/RewardChoiceId'
import type { RewardClaimRequestId } from '@/objects/rewards/RewardClaimRequestId'
export type ClaimTaskRewardResponse = { reward: RewardMilestoneView }
export class ClaimTaskRewardAPI extends APIMessage<ClaimTaskRewardResponse> {
  readonly milestoneId: RewardMilestoneId
  readonly choiceId: RewardChoiceId
  readonly requestId: RewardClaimRequestId
  constructor(milestoneId: RewardMilestoneId, choiceId: RewardChoiceId, requestId: RewardClaimRequestId) {
    super()
    this.milestoneId = milestoneId
    this.choiceId = choiceId
    this.requestId = requestId
  }
}
