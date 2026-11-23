import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { FrictionObstacleRecord } from '@/objects/insights/FrictionObstacleRecord'
import type { FrictionCategory } from '@/objects/insights/FrictionCategory'
import type { FrictionImpact } from '@/objects/insights/FrictionImpact'

export class CreateFrictionAPI extends APIMessage<FrictionObstacleRecord> {
  readonly commitmentId: CommitmentId | null
  readonly category: FrictionCategory
  readonly description: string
  readonly impact: FrictionImpact

  constructor(input: {
    commitmentId: CommitmentId | null
    category: FrictionCategory
    description: string
    impact: FrictionImpact
  }) {
    super()
    this.commitmentId = input.commitmentId
    this.category = input.category
    this.description = input.description
    this.impact = input.impact
  }
}
