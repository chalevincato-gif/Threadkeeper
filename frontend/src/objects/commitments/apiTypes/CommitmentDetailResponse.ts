import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'
import type { RiskReport } from '@/objects/commitments/apiTypes/RiskReport'

export interface CommitmentDetailResponse {
  commitment: CommitmentRecord
  risk: RiskReport
  blockedBy: CommitmentRecord[]
  blocking: CommitmentRecord[]
  waitingItems: WaitingItemRecord[]
}
