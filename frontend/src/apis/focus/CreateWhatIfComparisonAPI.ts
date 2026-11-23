import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { APIMessage } from '@/system/api/APIMessage'
import type { WhatIfEvaluation } from '@/objects/focus/apiTypes/WhatIfEvaluation'

export class CreateWhatIfComparisonAPI extends APIMessage<WhatIfEvaluation> {
  readonly commitmentId: CommitmentId | null
  readonly optionA: string
  readonly optionB: string
  readonly effortA: number
  readonly effortB: number
  readonly impactA: number
  readonly impactB: number

  constructor(input: {
    commitmentId: CommitmentId | null
    optionA: string
    optionB: string
    effortA: number
    effortB: number
    impactA: number
    impactB: number
  }) {
    super()
    this.commitmentId = input.commitmentId
    this.optionA = input.optionA
    this.optionB = input.optionB
    this.effortA = input.effortA
    this.effortB = input.effortB
    this.impactA = input.impactA
    this.impactB = input.impactB
  }
}
