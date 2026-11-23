import type { FrictionObstacleId } from '@/objects/insights/FrictionObstacleId'
import { APIMessage } from '@/system/api/APIMessage'
import type { FrictionObstacleRecord } from '@/objects/insights/FrictionObstacleRecord'

export class ResolveFrictionAPI extends APIMessage<FrictionObstacleRecord> {
  readonly id: FrictionObstacleId

  constructor(id: FrictionObstacleId) {
    super()
    this.id = id
  }
}
