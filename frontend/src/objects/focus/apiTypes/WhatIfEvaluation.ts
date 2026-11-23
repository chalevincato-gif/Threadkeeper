import type { WhatIfComparisonRecord } from '@/objects/focus/WhatIfComparisonRecord'

export interface WhatIfEvaluation {
  comparison: WhatIfComparisonRecord
  scoreA: number
  scoreB: number
  recommendation: string
}
