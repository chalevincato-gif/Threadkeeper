import { Link } from 'react-router-dom'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { RiskBadge } from '@/components/ui/RiskBadge'
import { StatusBadge } from '@/components/ui/StatusBadge'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { CommitmentStatus } from '@/objects/commitments/CommitmentStatus'
import type { RiskReport } from '@/objects/commitments/apiTypes/RiskReport'

const manualStatuses: CommitmentStatus[] = ['active', 'waiting', 'blocked']

const statusKeys = {
  active: 'status.active',
  waiting: 'status.waiting',
  blocked: 'status.blocked',
  completed: 'status.completed',
  cancelled: 'status.cancelled',
} as const

const priorityKeys = { low: 'priority.low', medium: 'priority.medium', high: 'priority.high' } as const

export function WorkspaceHeader({
  commitment,
  risk,
  onChangeStatus,
  onComplete,
  onReopen,
  onDelete,
}: {
  commitment: CommitmentRecord
  risk: RiskReport
  onChangeStatus: (status: CommitmentStatus) => void
  onComplete: () => void
  onReopen: () => void
  onDelete: () => void
}) {
  const { t } = useI18n()
  return (
    <div className="space-y-3">
      <Link to="/commitments" className="text-sm text-soft transition-colors hover:text-clay">
        {t('workspace.back')}
      </Link>
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0">
          <h1 className="font-display text-[26px] leading-tight text-ink">{commitment.title}</h1>
          <div className="mt-2 flex flex-wrap items-center gap-2">
            <StatusBadge status={commitment.status} />
            <Badge tone="gray">{commitment.estimatedMinutes == null ? t('estimate.none') : t('estimate.value', { minutes: commitment.estimatedMinutes })}</Badge>
            <RiskBadge level={risk.level} />
            <Badge tone="gray">{t('priority.badge', { priority: t(priorityKeys[commitment.priority]) })}</Badge>
            {commitment.area && <Badge tone="clay">{commitment.area}</Badge>}
            {commitment.deadline && <Badge tone="blue">{t('common.due', { date: commitment.deadline })}</Badge>}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {(manualStatuses as string[]).includes(commitment.status) && (
            <select
              value={commitment.status}
              onChange={(event) => onChangeStatus(event.target.value as CommitmentStatus)}
              className="rounded-lg border border-line bg-surface px-2.5 py-2 text-sm text-ink focus:border-clay focus:outline-none"
            >
              {manualStatuses.map((status) => (
                <option key={status} value={status}>
                  {t(statusKeys[status])}
                </option>
              ))}
            </select>
          )}
          {commitment.status === 'completed' ? (
            <Button onClick={onReopen}>{t('workspace.reopen')}</Button>
          ) : (
            <Button variant="success" onClick={onComplete}>
              {t('workspace.markCompleted')}
            </Button>
          )}
          <Button variant="danger" onClick={onDelete}>
            {t('common.delete')}
          </Button>
        </div>
      </div>
    </div>
  )
}
