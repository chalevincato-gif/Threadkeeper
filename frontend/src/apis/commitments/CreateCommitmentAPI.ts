import { APIMessage } from '@/system/api/APIMessage'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { Priority } from '@/objects/commitments/Priority'

export class CreateCommitmentAPI extends APIMessage<CommitmentRecord> {
  readonly estimatedMinutes: number | null
  readonly title: string
  readonly description: string
  readonly area: string
  readonly priority: Priority
  readonly deadline: string | null
  readonly consequenceOfDelay: string
  readonly nextAction: string
  readonly nextActionDate: string | null

  constructor(input: {
    estimatedMinutes?: number | null
    title: string
    description: string
    area: string
    priority: Priority
    deadline: string | null
    consequenceOfDelay: string
    nextAction: string
    nextActionDate: string | null
  }) {
    super()
    this.estimatedMinutes = input.estimatedMinutes ?? null
    this.title = input.title
    this.description = input.description
    this.area = input.area
    this.priority = input.priority
    this.deadline = input.deadline
    this.consequenceOfDelay = input.consequenceOfDelay
    this.nextAction = input.nextAction
    this.nextActionDate = input.nextActionDate
  }
}
