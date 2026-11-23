import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentListResponse } from '@/objects/commitments/apiTypes/CommitmentListResponse'

export class ListCommitmentsAPI extends APIMessage<CommitmentListResponse> {
  readonly keyword: string

  constructor(keyword: string) {
    super()
    this.keyword = keyword
  }
}
