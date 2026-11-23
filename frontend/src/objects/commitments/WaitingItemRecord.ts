import type { WaitingItemId } from '@/objects/commitments/WaitingItemId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export type WaitingStatus = 'pending' | 'received'

export interface WaitingItemRecord {
  id: WaitingItemId
  commitmentId: CommitmentId
  personOrOrganization: string
  expectedDescription: string
  requestDate: string
  followUpDate: string
  lastFollowUpDate: string | null
  status: WaitingStatus
  createdAt: string
  updatedAt: string
}
