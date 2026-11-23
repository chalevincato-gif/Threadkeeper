import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { RiskReport } from '@/objects/commitments/apiTypes/RiskReport'

export interface CommitmentWithRisk {
  commitment: CommitmentRecord
  risk: RiskReport
  blockerTitles: string[]
}
