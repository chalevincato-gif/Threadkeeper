import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { TimeInterval } from '@/objects/schedule/ScheduleEvent'
export interface PlanningCandidate { commitment: CommitmentRecord; risk: 'low' | 'medium' | 'high'; remainingMinutes: number | null; suggestedMinutes: number; reasons: string[] }
export interface PlanningResponse { recommended: PlanningCandidate | null; alternatives: PlanningCandidate[]; slot: { interval: TimeInterval } | null; availableMinutes: number; messages: string[]; longerSlot?: {interval:TimeInterval} | null }
