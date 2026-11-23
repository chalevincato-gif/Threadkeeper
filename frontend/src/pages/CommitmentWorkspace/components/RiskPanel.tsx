import { Card } from '@/components/ui/Card'
import { useI18n } from '@/system/i18n/useI18n'
import { useServerText } from '@/system/i18n/serverText'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { RiskReport } from '@/objects/commitments/apiTypes/RiskReport'

export function RiskPanel({ commitment, risk }: { commitment: CommitmentRecord; risk: RiskReport }) {
  const { t } = useI18n()
  const st = useServerText()
  const tone = risk.level === 'high' ? 'honey' : risk.level === 'medium' ? 'honey' : undefined
  return (
    <Card tone={tone}>
      <h2 className="font-display text-lg text-ink">{t('workspace.risk.title')}</h2>
      {risk.reasons.length === 0 ? (
        <p className="mt-2 text-sm leading-relaxed text-soft">{t('workspace.risk.empty')}</p>
      ) : (
        <ul className="mt-2 space-y-1.5">
          {risk.reasons.map((reason, index) => (
            <li key={index} className="flex gap-2 text-sm leading-relaxed text-ink">
              <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-clay/70" />
              <span>{st(reason)}</span>
            </li>
          ))}
        </ul>
      )}
      {commitment.consequenceOfDelay && (
        <p className="mt-3 text-sm leading-relaxed text-soft">
          <span className="font-medium text-ink">{t('workspace.risk.ifDelayed')}</span>{' '}
          {commitment.consequenceOfDelay}
        </p>
      )}
      {risk.recommendedNextAction && (
        <div className="mt-3 rounded-xl border border-sage/30 bg-sage-soft/50 px-3 py-2 text-sm leading-relaxed text-ink">
          <span className="font-semibold">{t('workspace.risk.recommended')}</span> {st(risk.recommendedNextAction)}
        </div>
      )}
    </Card>
  )
}
