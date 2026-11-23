import { Card } from '@/components/ui/Card'
import { useI18n } from '@/system/i18n/useI18n'
import { WaitingItems } from '@/pages/WaitingOn/components/WaitingItems'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'

export function WaitingPanel({ waitingItems, commitment, onChanged }: {
  waitingItems: WaitingItemRecord[]; commitment: CommitmentRecord; onChanged: () => Promise<void>
}) {
  const { t } = useI18n()
  return <Card>
    <h2 className="mb-3 font-display text-lg text-ink">{t('workspace.waiting.title')}</h2>
    <WaitingItems items={waitingItems} commitments={[commitment]} onChanged={onChanged} initialFilter="all" />
  </Card>
}
