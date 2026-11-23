import type { RewardChoiceId } from './RewardChoiceId'
import type { RewardClaimRequestId } from './RewardClaimRequestId'
export type RewardClaim = { readonly choiceId: RewardChoiceId; readonly requestId: RewardClaimRequestId; readonly claimedAt: string }
