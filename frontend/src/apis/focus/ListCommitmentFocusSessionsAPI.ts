import { APIMessage } from '@/system/api/APIMessage'
import type { FocusSession } from '@/objects/focus/FocusSession'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export class ListCommitmentFocusSessionsAPI extends APIMessage<FocusSession[]> {
 readonly commitmentId: CommitmentId
 constructor(commitmentId: CommitmentId) { super(); this.commitmentId = commitmentId }
}
