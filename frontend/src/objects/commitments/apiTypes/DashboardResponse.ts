import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export interface DashboardResponse {
  activeCount: number
  atRiskCount: number
  atRisk: CommitmentWithRisk[]
  overdueFollowUps: WaitingItemRecord[]
  upcoming: CommitmentWithRisk[]
}
