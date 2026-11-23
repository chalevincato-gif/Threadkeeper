import { Badge } from '@/components/ui/Badge'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentStatus } from '@/objects/commitments/CommitmentStatus'

const toneOf: Record<CommitmentStatus, 'gray' | 'blue' | 'amber' | 'red' | 'green'> = {
  active: 'blue',
  waiting: 'amber',
  blocked: 'red',
  completed: 'green',
  cancelled: 'gray',
}

const labelOf: Record<CommitmentStatus, 'status.active' | 'status.waiting' | 'status.blocked' | 'status.completed' | 'status.cancelled'> = {
  active: 'status.active',
  waiting: 'status.waiting',
  blocked: 'status.blocked',
  completed: 'status.completed',
  cancelled: 'status.cancelled',
}

export function StatusBadge({ status }: { status: CommitmentStatus }) {
  const { t } = useI18n()
  return <Badge tone={toneOf[status]}>{t(labelOf[status])}</Badge>
}
