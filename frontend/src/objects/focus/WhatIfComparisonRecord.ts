import type { WhatIfComparisonId } from '@/objects/focus/WhatIfComparisonId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export interface WhatIfComparisonRecord {
  id: WhatIfComparisonId
  commitmentId: CommitmentId | null
  optionA: string
  optionB: string
  effortA: number
  effortB: number
  impactA: number
  impactB: number
  createdAt: string
}
