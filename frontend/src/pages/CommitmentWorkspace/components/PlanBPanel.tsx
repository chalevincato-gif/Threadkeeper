import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { Notice } from '@/components/ui/Notice'
import { useI18n } from '@/system/i18n/useI18n'
import type { RiskLevel } from '@/objects/commitments/RiskLevel'

export function PlanBPanel({
  riskLevel,
  planBText,
  planBMessage,
  onTextChange,
  onSave,
}: {
  riskLevel: RiskLevel
  planBText: string
  planBMessage: string | null
  onTextChange: (text: string) => void
  onSave: () => void
}) {
  const { t, language } = useI18n()
  const divider='\n\nPlan C:\n'
  const [planB, ...rest]=planBText.split(divider)
  const planC=rest.join(divider)
  const needsPlan = riskLevel !== 'low'
  return (
    <Card tone={needsPlan ? 'honey' : undefined}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-lg text-ink">{t('workspace.planB.title')}</h2>
        {needsPlan && <Badge tone="amber">{t('workspace.planB.badge')}</Badge>}
      </div>
      <p className="mt-1 text-sm leading-relaxed text-soft">{t('workspace.planB.hint')}</p>
      {planBMessage && (
        <div className="mt-3">
          <Notice tone="success">{planBMessage}</Notice>
        </div>
      )}
      <textarea
        aria-label="Plan B"
        value={planB}
        onChange={(event) => onTextChange(event.target.value + (planC ? divider + planC : ''))}
        maxLength={Math.max(0,500-planC.length-(planC?divider.length:0))}
        rows={3}
        placeholder={t('workspace.planB.placeholder')}
        className="mt-3 w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20"
      />
      <label className="mt-4 block text-sm font-medium" htmlFor="backup-plan-c">Plan C <span className="font-normal text-soft">({language==='zh'?"可选":"optional"})</span></label>
      <textarea id="backup-plan-c" rows={2} value={planC} maxLength={Math.max(0,500-planB.length-divider.length)} onChange={e=>onTextChange(planB+(e.target.value?divider+e.target.value:''))} className="mt-2 w-full rounded-lg border border-line bg-surface p-3 text-sm" placeholder={language==='zh'?"如果备用方案也行不通…":"If your backup plan also falls through…"}/>
      <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
        <span className="text-xs text-soft">{t('common.characters', { count: planBText.length })}</span>
        <Button variant="primary" onClick={onSave}>
          {t('workspace.planB.save')}
        </Button>
      </div>
    </Card>
  )
}
