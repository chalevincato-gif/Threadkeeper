import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
interface CommitmentTimeSummary { estimatedMinutes: number | null; actualMinutes: number; completedSessions: number; pausedSessions: number; remainingMinutes: number | null }
export class GetCommitmentTimeSummaryAPI extends APIMessage<CommitmentTimeSummary> {
 readonly commitmentId: CommitmentId
 constructor(commitmentId: CommitmentId) { super(); this.commitmentId=commitmentId }
}
