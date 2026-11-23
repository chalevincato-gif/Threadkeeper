import type { RiskLevel } from '@/objects/commitments/RiskLevel'

export interface RiskReport {
  level: RiskLevel
  reasons: string[]
  recommendedNextAction: string
}
