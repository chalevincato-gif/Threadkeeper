import type { FrictionObstacleId } from '@/objects/insights/FrictionObstacleId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { FrictionCategory } from '@/objects/insights/FrictionCategory'
import type { FrictionImpact } from '@/objects/insights/FrictionImpact'

export interface FrictionObstacleRecord {
  id: FrictionObstacleId
  commitmentId: CommitmentId | null
  category: FrictionCategory
  description: string
  impact: FrictionImpact
  resolved: boolean
  createdAt: string
}
