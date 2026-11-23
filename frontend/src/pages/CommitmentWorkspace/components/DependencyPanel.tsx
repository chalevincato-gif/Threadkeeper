import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { StatusBadge } from '@/components/ui/StatusBadge'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'

const fieldClass = 'w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink focus:border-clay focus:outline-none'

export function DependencyPanel({
  blockedBy,
  blocking,
  blockerCandidates,
  selectedBlocker,
  onSelectBlocker,
  onAdd,
  onRemove,
}: {
  blockedBy: CommitmentRecord[]
  blocking: CommitmentRecord[]
  blockerCandidates: CommitmentRecord[]
  selectedBlocker: string
  onSelectBlocker: (id: CommitmentId) => void
  onAdd: () => void
  onRemove: (blockerId: CommitmentId) => void
}) {
  const { t } = useI18n()
  return (
    <Card>
      <h2 className="font-display text-lg text-ink">{t('workspace.deps.title')}</h2>
      {blockedBy.length === 0 ? (
        <p className="mt-2 text-sm leading-relaxed text-soft">{t('workspace.deps.empty')}</p>
      ) : (
        <div className="mt-2 space-y-2">
          {blockedBy.map((blocker) => (
            <div
              key={blocker.id}
              className="flex items-center justify-between gap-2 rounded-lg border border-line bg-muted/50 px-3 py-2"
            >
              <div className="flex min-w-0 items-center gap-2 text-sm">
                <StatusBadge status={blocker.status} />
                <Link
                  to={`/commitments/${blocker.id}`}
                  className="truncate font-medium text-ink underline-offset-2 hover:text-clay hover:underline"
                >
                  {blocker.title}
                </Link>
              </div>
              <button
                onClick={() => onRemove(blocker.id)}
                className="shrink-0 text-xs text-danger underline-offset-2 hover:underline"
              >
                {t('common.remove')}
              </button>
            </div>
          ))}
        </div>
      )}
      <div className="mt-3 flex gap-2">
        <select value={selectedBlocker} onChange={(event) => onSelectBlocker(toCommitmentId(event.target.value))} className={fieldClass}>
          <option value="">{t('workspace.deps.selectPlaceholder')}</option>
          {blockerCandidates.map((candidate) => (
            <option key={candidate.id} value={candidate.id}>
              {candidate.title}
            </option>
          ))}
        </select>
        <Button size="sm" variant="primary" disabled={!selectedBlocker} onClick={onAdd} className="shrink-0">
          {t('workspace.deps.add')}
        </Button>
      </div>

      {blocking.length > 0 && (
        <div className="mt-4 border-t border-line pt-3">
          <h3 className="text-sm font-semibold text-ink">{t('workspace.deps.blocks')}</h3>
          <div className="mt-1 space-y-1">
            {blocking.map((blocked) => (
              <Link
                key={blocked.id}
                to={`/commitments/${blocked.id}`}
                className="block text-sm text-soft underline-offset-2 hover:text-clay hover:underline"
              >
                → {blocked.title}
              </Link>
            ))}
          </div>
        </div>
      )}
    </Card>
  )
}
