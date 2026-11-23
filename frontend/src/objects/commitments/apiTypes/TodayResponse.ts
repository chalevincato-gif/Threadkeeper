import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export interface TodayResponse {
  today: string
  overdueCommitments: CommitmentWithRisk[]
  dueTodayActions: CommitmentWithRisk[]
  deadlinesToday: CommitmentWithRisk[]
  overdueFollowUps: WaitingItemRecord[]
}
