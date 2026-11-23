import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { RiskLevel } from '@/objects/commitments/RiskLevel'
import type { TimelineEntryKind } from '@/objects/commitments/TimelineEntryKind'

export interface TimelineEntry {
  date: string
  kind: TimelineEntryKind
  commitmentId: CommitmentId
  commitmentTitle: string
  detail: string
  riskLevel: RiskLevel
}
