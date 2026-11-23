import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'

export interface CommitmentListResponse {
  commitments: CommitmentWithRisk[]
}
