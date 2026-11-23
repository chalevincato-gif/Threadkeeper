import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { FrictionObstacleListResponse } from '@/objects/insights/apiTypes/FrictionObstacleListResponse'

export class ListFrictionAPI extends APIMessage<FrictionObstacleListResponse> {
  readonly commitmentId: CommitmentId | null

  constructor(commitmentId: CommitmentId | null) {
    super()
    this.commitmentId = commitmentId
  }
}
