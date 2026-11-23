declare const brand: unique symbol
export type WaitingItemId = string & { readonly [brand]: 'WaitingItemId' }
// Conversion is restricted to wire/route/form boundaries; JSON remains a string.
export function toWaitingItemId(value: string): WaitingItemId { return value as WaitingItemId }
