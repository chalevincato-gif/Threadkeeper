import type { RewardChoiceId } from './RewardChoiceId'
import type { RewardMilestoneId } from './RewardMilestoneId'
export type RewardChoice = { readonly choiceId: RewardChoiceId; readonly milestoneId: RewardMilestoneId; readonly description: string; readonly position: number }
