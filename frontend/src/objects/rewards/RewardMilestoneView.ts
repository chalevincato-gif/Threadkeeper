import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentCompletionId } from '@/objects/commitments/CommitmentCompletionId'
import type { RewardMilestoneId } from './RewardMilestoneId'
import type { RewardProgress } from './RewardProgress'
import type { RewardChoice } from './RewardChoice'
import type { RewardClaim } from './RewardClaim'
export type RewardMilestoneView = {
  readonly milestoneId: RewardMilestoneId
  readonly commitmentId: CommitmentId | null
  readonly taskTitle: string
  readonly progress: RewardProgress
  readonly version: number
  readonly createdAt: string
  readonly achievedAt: string | null
  readonly archivedAt: string | null
  readonly sourceDeleted: boolean
  readonly completionEventId: CommitmentCompletionId | null
  readonly choices: readonly RewardChoice[]
  readonly claim: RewardClaim | null
}
export type RewardChoiceInput = { readonly description: string }
