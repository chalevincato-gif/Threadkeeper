import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentStatus } from '@/objects/commitments/CommitmentStatus'
import type { Priority } from '@/objects/commitments/Priority'

export interface CommitmentRecord {
  id: CommitmentId
  title: string
  description: string
  area: string
  status: CommitmentStatus
  priority: Priority
  deadline: string | null
  consequenceOfDelay: string
  nextAction: string
  nextActionDate: string | null
  planB: string
  createdAt: string
  estimatedMinutes?: number | null
  updatedAt: string
}
