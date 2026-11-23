import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { Priority } from '@/objects/commitments/Priority'
import type { AcademicCourseId } from './AcademicCourseId'
import type { AcademicMilestoneId } from './AcademicMilestoneId'
import type { AcademicKind } from './AcademicKind'
export type AcademicTaskInput = { title: string; priority: Priority; deadline: string|null; estimatedMinutes: number|null }
export type AcademicMilestoneRecord = { readonly milestoneId: AcademicMilestoneId; readonly courseId: AcademicCourseId; readonly commitmentId: CommitmentId; readonly kind: AcademicKind; readonly parentId: AcademicMilestoneId|null; readonly version: number }
