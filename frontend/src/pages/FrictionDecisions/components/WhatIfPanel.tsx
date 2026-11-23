import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CreateWhatIfComparisonAPI } from '@/apis/focus/CreateWhatIfComparisonAPI'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import { useServerText } from '@/system/i18n/serverText'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { WhatIfEvaluation } from '@/objects/focus/apiTypes/WhatIfEvaluation'

const ratings = [1, 2, 3, 4, 5]

const fieldClass =
  'w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20'

type NoticeState = { tone: 'success' | 'error'; message: string } | null

export function WhatIfPanel({
  comparisons,
  commitments,
  onChanged,
}: {
  comparisons: WhatIfEvaluation[]
  commitments: CommitmentRecord[]
  onChanged: () => Promise<void>
}) {
  const { t } = useI18n()
  const st = useServerText()
  const [form, setForm] = useState({
    commitmentId: '',
    optionA: '',
    optionB: '',
    effortA: '3',
    effortB: '3',
    impactA: '3',
    impactB: '3',
  })
  const [submitting, setSubmitting] = useState(false)
  const [notice, setNotice] = useState<NoticeState>(null)

  const titles = new Map(commitments.map((commitment) => [commitment.id, commitment.title]))

  const create = async () => {
    if (!form.optionA.trim() || !form.optionB.trim()) {
      setNotice({ tone: 'error', message: t('whatif.errBoth') })
      return
    }
    if (form.optionA.trim().toLowerCase() === form.optionB.trim().toLowerCase()) {
      setNotice({ tone: 'error', message: t('whatif.errSame') })
      return
    }
    setSubmitting(true)
    setNotice(null)
    try {
      await sendAPI(
        new CreateWhatIfComparisonAPI({
          commitmentId: form.commitmentId ? toCommitmentId(form.commitmentId) : null,
          optionA: form.optionA,
          optionB: form.optionB,
          effortA: Number(form.effortA),
          effortB: Number(form.effortB),
          impactA: Number(form.impactA),
          impactB: Number(form.impactB),
        }),
      )
      setForm((current) => ({ ...current, optionA: '', optionB: '' }))
      setNotice({ tone: 'success', message: t('whatif.scored') })
      await onChanged()
    } catch {
      setNotice({ tone: 'error', message: t('whatif.errCreate') })
    } finally {
      setSubmitting(false)
    }
  }

  const ratingSelect = (field: 'effortA' | 'effortB' | 'impactA' | 'impactB', label: string) => (
    <div>
      <div className="mb-1 text-xs text-soft">{label}</div>
      <select
        value={form[field]}
        onChange={(event) => setForm((current) => ({ ...current, [field]: event.target.value }))}
        className={fieldClass}
      >
        {ratings.map((rating) => (
          <option key={rating} value={rating}>
            {rating}
          </option>
        ))}
      </select>
    </div>
  )

  const optionScoreCard = (option: string, effort: number, impact: number, score: number, tone: 'sage' | 'honey') => (
    <div className={`rounded-xl border p-3 ${tone === 'sage' ? 'border-sage/30 bg-sage-soft/40' : 'border-honey/30 bg-honey-soft/40'}`}>
      <div className="text-sm font-medium text-ink">{option}</div>
      <div className="mt-1 text-xs text-soft">{t('whatif.effortImpact', { effort, impact })}</div>
      <div className="mt-1 font-display text-lg text-ink">{t('whatif.score', { score })}</div>
    </div>
  )

  return (
    <section className="space-y-4">
      <div>
        <h2 className="font-display text-xl text-ink">{t('whatif.title')}</h2>
        <p className="mt-1 text-sm leading-relaxed text-soft">{t('whatif.subtitle')}</p>
      </div>

      {notice && <Notice tone={notice.tone}>{notice.message}</Notice>}

      <div className="grid gap-4 md:grid-cols-3">
        <Card className="space-y-3">
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('whatif.commitmentOptional')}</label>
            <select
              value={form.commitmentId}
              onChange={(event) => setForm((current) => ({ ...current, commitmentId: event.target.value }))}
              className={fieldClass}
            >
              <option value="">{t('whatif.standalone')}</option>
              {commitments.map((commitment) => (
                <option key={commitment.id} value={commitment.id}>
                  {commitment.title}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('whatif.optionA')}</label>
            <input
              maxLength={200}
              value={form.optionA}
              onChange={(event) => setForm((current) => ({ ...current, optionA: event.target.value }))}
              placeholder={t('whatif.optionAPlaceholder')}
              className={fieldClass}
            />
            <div className="mt-2 grid grid-cols-2 gap-2">
              {ratingSelect('effortA', t('whatif.effortOf', { option: t('whatif.optionA') }))}
              {ratingSelect('impactA', t('whatif.impactOf', { option: t('whatif.optionA') }))}
            </div>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('whatif.optionB')}</label>
            <input
              maxLength={200}
              value={form.optionB}
              onChange={(event) => setForm((current) => ({ ...current, optionB: event.target.value }))}
              placeholder={t('whatif.optionBPlaceholder')}
              className={fieldClass}
            />
            <div className="mt-2 grid grid-cols-2 gap-2">
              {ratingSelect('effortB', t('whatif.effortOf', { option: t('whatif.optionB') }))}
              {ratingSelect('impactB', t('whatif.impactOf', { option: t('whatif.optionB') }))}
            </div>
          </div>
          <Button variant="primary" disabled={submitting} onClick={() => void create()} className="w-full">
            {t('whatif.compare')}
          </Button>
        </Card>

        <div className="space-y-2 md:col-span-2">
          {comparisons.length === 0 ? (
            <EmptyState body={t('whatif.empty')} />
          ) : (
            comparisons.map((evaluation) => {
              const aWins = evaluation.scoreA >= evaluation.scoreB
              return (
                <div key={evaluation.comparison.id} className="rounded-xl border border-line bg-surface p-4">
                  <div className="grid gap-3 sm:grid-cols-2">
                    {optionScoreCard(
                      evaluation.comparison.optionA,
                      Number(evaluation.comparison.effortA),
                      Number(evaluation.comparison.impactA),
                      Number(evaluation.scoreA),
                      aWins ? 'sage' : 'honey',
                    )}
                    {optionScoreCard(
                      evaluation.comparison.optionB,
                      Number(evaluation.comparison.effortB),
                      Number(evaluation.comparison.impactB),
                      Number(evaluation.scoreB),
                      aWins ? 'honey' : 'sage',
                    )}
                  </div>
                  <div className="mt-3 rounded-xl border border-info/25 bg-info-soft/50 px-3 py-2 text-sm leading-relaxed text-ink">
                    {st(evaluation.recommendation)}
                  </div>
                  {evaluation.comparison.commitmentId && titles.has(evaluation.comparison.commitmentId) && (
                    <Link
                      to={`/commitments/${evaluation.comparison.commitmentId}`}
                      className="mt-2 inline-block text-xs text-clay underline-offset-2 hover:underline"
                    >
                      {titles.get(evaluation.comparison.commitmentId)}
                    </Link>
                  )}
                </div>
              )
            })
          )}
        </div>
      </div>
    </section>
  )
}
