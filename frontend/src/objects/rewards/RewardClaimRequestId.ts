declare const brand: unique symbol
export type RewardClaimRequestId = string & { readonly [brand]: 'RewardClaimRequestId' }
export function toRewardClaimRequestId(value: string): RewardClaimRequestId { return value as RewardClaimRequestId }
