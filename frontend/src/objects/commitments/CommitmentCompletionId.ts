declare const brand: unique symbol
export type CommitmentCompletionId = string & { readonly [brand]: 'CommitmentCompletionId' }
export function toCommitmentCompletionId(value: string): CommitmentCompletionId { return value as CommitmentCompletionId }
