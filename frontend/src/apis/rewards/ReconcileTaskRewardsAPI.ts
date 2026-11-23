import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
export type ReconcileTaskRewardsResponse = { rewards: RewardMilestoneView[]; newlyAchievedMilestoneIds: RewardMilestoneId[] }
export class ReconcileTaskRewardsAPI extends APIMessage<ReconcileTaskRewardsResponse> {
  readonly milestoneIds: readonly RewardMilestoneId[]
  constructor(milestoneIds: readonly RewardMilestoneId[]) {
    super()
    this.milestoneIds = milestoneIds
  }
}
