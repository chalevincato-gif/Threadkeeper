declare const brand: unique symbol
export type CommitmentId = string & { readonly [brand]: 'CommitmentId' }
// Conversion is restricted to wire/route/form boundaries; JSON remains a string.
export function toCommitmentId(value: string): CommitmentId { return value as CommitmentId }
