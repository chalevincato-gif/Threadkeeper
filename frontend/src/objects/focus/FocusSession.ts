import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export interface FocusSession {
 readonly id: string
 readonly commitmentId: CommitmentId | null
 readonly commitmentTitleSnapshot: string
 readonly status: 'running' | 'paused' | 'completed'
 readonly startedAt: string
 readonly endedAt: string | null
 readonly actualSeconds: number
 readonly measuredAt: string
}
