declare const brand: unique symbol
export type RewardChoiceId = string & { readonly [brand]: 'RewardChoiceId' }
export function toRewardChoiceId(value: string): RewardChoiceId { return value as RewardChoiceId }
