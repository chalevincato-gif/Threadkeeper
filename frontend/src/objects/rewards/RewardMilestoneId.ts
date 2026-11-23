declare const brand: unique symbol
export type RewardMilestoneId = string & { readonly [brand]: 'RewardMilestoneId' }
export function toRewardMilestoneId(value: string): RewardMilestoneId { return value as RewardMilestoneId }
