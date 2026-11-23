export interface FocusReviewResponse {
 totalMinutes: number; sessionCount: number; averageSessionMinutes: number; completedEstimatedCommitments: number; unestimatedWithActual: number
 commitments: {title: string; estimatedMinutes: number | null; actualMinutes: number; differenceMinutes: number | null; variancePercent: number | null; completed: boolean}[]
 days: {date: string; focusMinutes: number; occupiedMinutes: number; availableMinutes: number; fixedActivities: number; completedCommitmentIds: import('@/objects/commitments/CommitmentId').CommitmentId[]}[]
 weeks: {startDate: string; minutes: number; activeDays: number}[]
 unfinishedHighPriority: string[]
 observations: string[]
}
