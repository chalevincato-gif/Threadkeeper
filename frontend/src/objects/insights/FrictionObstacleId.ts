declare const brand: unique symbol
export type FrictionObstacleId = string & { readonly [brand]: 'FrictionObstacleId' }
// Conversion is restricted to wire/route/form boundaries; JSON remains a string.
export function toFrictionObstacleId(value: string): FrictionObstacleId { return value as FrictionObstacleId }
