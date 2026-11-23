import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
export type ArchiveTaskRewardResponse = { reward: RewardMilestoneView }
export class ArchiveTaskRewardAPI extends APIMessage<ArchiveTaskRewardResponse> {
  readonly milestoneId: RewardMilestoneId
  readonly expectedVersion: number
  constructor(milestoneId: RewardMilestoneId, expectedVersion: number) {
    super()
    this.milestoneId = milestoneId
    this.expectedVersion = expectedVersion
  }
}
