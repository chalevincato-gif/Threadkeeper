import { Badge } from '@/components/ui/Badge'
import { useI18n } from '@/system/i18n/useI18n'
import type { RiskLevel } from '@/objects/commitments/RiskLevel'

const toneOf: Record<RiskLevel, 'green' | 'amber' | 'red'> = {
  low: 'green',
  medium: 'amber',
  high: 'red',
}

const labelOf: Record<RiskLevel, 'risk.low' | 'risk.medium' | 'risk.high'> = {
  low: 'risk.low',
  medium: 'risk.medium',
  high: 'risk.high',
}

export function RiskBadge({ level }: { level: RiskLevel }) {
  const { t } = useI18n()
  return <Badge tone={toneOf[level]}>{t(labelOf[level])}</Badge>
}
