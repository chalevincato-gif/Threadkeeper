import type { SemesterId } from './SemesterId'
export type SemesterRecord = { readonly semesterId: SemesterId; readonly name: string; readonly startDate: string; readonly endDate: string; readonly zoneId: string; readonly archived: boolean; readonly version: number }
