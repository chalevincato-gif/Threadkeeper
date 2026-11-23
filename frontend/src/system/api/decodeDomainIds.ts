import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import { toSemesterId } from '@/objects/academics/SemesterId'
import { toAcademicCourseId } from '@/objects/academics/AcademicCourseId'
import { toAcademicMilestoneId } from '@/objects/academics/AcademicMilestoneId'
import { toScheduleEventId } from '@/objects/schedule/ScheduleEventId'
import { toWaitingItemId } from '@/objects/commitments/WaitingItemId'
import { toFrictionObstacleId } from '@/objects/insights/FrictionObstacleId'
import { toWhatIfComparisonId } from '@/objects/focus/WhatIfComparisonId'
import { toRewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
import { toRewardChoiceId } from '@/objects/rewards/RewardChoiceId'
import { toRewardClaimRequestId } from '@/objects/rewards/RewardClaimRequestId'
import { toCommitmentCompletionId } from '@/objects/commitments/CommitmentCompletionId'

export function decodeDomainIds(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(decodeDomainIds)
  if (value === null || typeof value !== 'object') return value
  const record = value as Record<string, unknown>
  return Object.fromEntries(Object.entries(record).map(([key, field]) => {
    if (key === 'completedCommitmentIds' && Array.isArray(field)) return [key, field.map(toCommitmentId)]
    if (typeof field !== 'string') return [key, decodeDomainIds(field)]
    if (key === 'semesterId') return [key, toSemesterId(field)]
    if (key === 'courseId') return [key, toAcademicCourseId(field)]
    if (key === 'parentId' || (key === 'milestoneId' && 'courseId' in record)) return [key, toAcademicMilestoneId(field)]
    if (key === 'milestoneId' || key === 'nextCursor') return [key, toRewardMilestoneId(field)]
    if (key === 'choiceId') return [key, toRewardChoiceId(field)]
    if (key === 'requestId') return [key, toRewardClaimRequestId(field)]
    if (key === 'completionEventId') return [key, toCommitmentCompletionId(field)]
    if (key === 'commitmentId' || key === 'blockingCommitmentId') return [key, toCommitmentId(field)]
    if (key === 'eventId') return [key, toScheduleEventId(field)]
    if (key !== 'id') return [key, field]
    if ('recurrence' in record || 'deleted' in record) return [key, toScheduleEventId(field)]
    if ('personOrOrganization' in record) return [key, toWaitingItemId(field)]
    if ('category' in record) return [key, toFrictionObstacleId(field)]
    if ('optionA' in record) return [key, toWhatIfComparisonId(field)]
    return [key, toCommitmentId(field)]
  }))
}
