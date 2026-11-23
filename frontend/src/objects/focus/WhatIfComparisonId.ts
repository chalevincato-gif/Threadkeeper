declare const brand: unique symbol
export type WhatIfComparisonId = string & { readonly [brand]: 'WhatIfComparisonId' }
// Conversion is restricted to wire/route/form boundaries; JSON remains a string.
export function toWhatIfComparisonId(value: string): WhatIfComparisonId { return value as WhatIfComparisonId }
