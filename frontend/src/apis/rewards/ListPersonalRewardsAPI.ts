import { APIMessage } from '@/system/api/APIMessage'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
export type ListPersonalRewardsResponse = { rewards: RewardMilestoneView[]; nextCursor: RewardMilestoneId | null }
export class ListPersonalRewardsAPI extends APIMessage<ListPersonalRewardsResponse> {
  readonly afterMilestoneId: RewardMilestoneId | null
  readonly limit: number
  constructor(afterMilestoneId: RewardMilestoneId | null, limit: number) {
    super()
    this.afterMilestoneId = afterMilestoneId
    this.limit = limit
  }
}
