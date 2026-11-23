declare const brand: unique symbol
export type SemesterId = string & { readonly [brand]: 'SemesterId' }
export function toSemesterId(value: string): SemesterId {
  if (!/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i.test(value)) throw new Error('Invalid SemesterId')
  return value as SemesterId
}
