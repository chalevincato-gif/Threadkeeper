declare const brand: unique symbol
export type AcademicMilestoneId = string & { readonly [brand]: 'AcademicMilestoneId' }
export function toAcademicMilestoneId(value: string): AcademicMilestoneId {
  if (!/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i.test(value)) throw new Error('Invalid AcademicMilestoneId')
  return value as AcademicMilestoneId
}
