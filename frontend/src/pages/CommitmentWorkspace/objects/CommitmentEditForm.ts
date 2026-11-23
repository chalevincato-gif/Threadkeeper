import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { Priority } from '@/objects/commitments/Priority'

export interface CommitmentEditForm {
  estimatedMinutes: string
  title: string
  description: string
  area: string
  priority: Priority
  deadline: string
  consequenceOfDelay: string
  nextAction: string
  nextActionDate: string
}

export function toEditForm(commitment: CommitmentRecord): CommitmentEditForm {
  return {
    estimatedMinutes: commitment.estimatedMinutes?.toString() ?? '',
    title: commitment.title,
    description: commitment.description,
    area: commitment.area,
    priority: commitment.priority,
    deadline: commitment.deadline ?? '',
    consequenceOfDelay: commitment.consequenceOfDelay,
    nextAction: commitment.nextAction,
    nextActionDate: commitment.nextActionDate ?? '',
  }
}
