import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { SemesterRecord } from './SemesterRecord'
import type { AcademicCourseRecord } from './AcademicCourseRecord'
import type { AcademicMilestoneRecord } from './AcademicMilestoneRecord'
export type ForecastIssue = 'missing_estimate'|'missing_deadline'|'estimate_exhausted'|'overdue'|'blocked'|'insufficient_capacity'|'start_earlier'|'outside_semester'
export type AcademicDay = { date: string; freeMinutes: number; capacityMinutes: number; recordedMinutes: number }
export type AcademicAllocation = { commitmentId: CommitmentId; date: string; minutes: number }
export type AcademicTaskForecast = { commitmentId: CommitmentId; remainingMinutes: number|null; suggestedStart: string|null; latestStart: string|null; unallocatedMinutes: number; issues: ForecastIssue[] }
export type AcademicWeek = { startDate: string; capacityMinutes: number; allocatedMinutes: number; dueMinutes: number; deadlineCount: number; overloaded: boolean }
export type SemesterJourneyResponse = { semesters: SemesterRecord[]; courses: AcademicCourseRecord[]; milestones: AcademicMilestoneRecord[]; commitments: CommitmentRecord[]; forecast: { days: AcademicDay[]; allocations: AcademicAllocation[]; tasks: AcademicTaskForecast[]; weeks: AcademicWeek[]; unknownEstimates: number; unknownDeadlines: number }; today: string }
