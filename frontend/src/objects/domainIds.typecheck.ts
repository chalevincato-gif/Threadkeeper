import type { CommitmentId } from './commitments/CommitmentId'
import type { WaitingItemId } from './commitments/WaitingItemId'
import type { FrictionObstacleId } from './insights/FrictionObstacleId'
import type { WhatIfComparisonId } from './focus/WhatIfComparisonId'
import type { MarkWaitingReceivedAPI } from '@/apis/commitments/MarkWaitingReceivedAPI'
import type { GetCommitmentDetailAPI } from '@/apis/commitments/GetCommitmentDetailAPI'
type Assert<T extends true> = T
type Distinct<A, B> = A extends B ? false : true
export type DomainIdChecks = [
  Assert<Distinct<CommitmentId, WaitingItemId>>,
  Assert<Distinct<WaitingItemId, CommitmentId>>,
  Assert<Distinct<FrictionObstacleId, WhatIfComparisonId>>,
  Assert<Distinct<FrictionObstacleId, CommitmentId>>,
  Assert<Distinct<WhatIfComparisonId, CommitmentId>>,
  Assert<Distinct<string, CommitmentId>>,
  Assert<Distinct<string, WaitingItemId>>,
  Assert<Distinct<CommitmentId, ConstructorParameters<typeof MarkWaitingReceivedAPI>[0]>>,
  Assert<Distinct<WaitingItemId, ConstructorParameters<typeof GetCommitmentDetailAPI>[0]>>
]
