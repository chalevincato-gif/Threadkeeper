import type { SemesterId } from './SemesterId'
import type { AcademicCourseId } from './AcademicCourseId'
export type AcademicCourseRecord = { readonly courseId: AcademicCourseId; readonly semesterId: SemesterId; readonly name: string; readonly code: string; readonly lecturer: string; readonly colour: 'sage'|'clay'|'info'|'honey'; readonly archived: boolean; readonly version: number }
