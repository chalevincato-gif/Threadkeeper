import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import type { FrictionObstacleId } from '@/objects/insights/FrictionObstacleId'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CreateFrictionAPI } from '@/apis/insights/CreateFrictionAPI'
import { ResolveFrictionAPI } from '@/apis/insights/ResolveFrictionAPI'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import type { MessageKey } from '@/system/i18n/messages'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { FrictionCategory } from '@/objects/insights/FrictionCategory'
import type { FrictionImpact } from '@/objects/insights/FrictionImpact'
import type { FrictionObstacleRecord } from '@/objects/insights/FrictionObstacleRecord'

const categories: FrictionCategory[] = ['time', 'energy', 'knowledge', 'people', 'motivation', 'environment']
const impacts: FrictionImpact[] = ['low', 'medium', 'high']

const categoryKeys: Record<FrictionCategory, MessageKey> = {
  time: 'category.time',
  energy: 'category.energy',
  knowledge: 'category.knowledge',
  people: 'category.people',
  motivation: 'category.motivation',
  environment: 'category.environment',
}

const impactKeys: Record<FrictionImpact, MessageKey> = {
  low: 'impact.low',
  medium: 'impact.medium',
  high: 'impact.high',
}

const impactTones: Record<FrictionImpact, 'green' | 'amber' | 'red'> = {
  low: 'green',
  medium: 'amber',
  high: 'red',
}

const fieldClass =
  'w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20'

type NoticeState = { tone: 'success' | 'error'; message: string } | null

export function FrictionPanel({
  obstacles,
  commitments,
  onChanged,
}: {
  obstacles: FrictionObstacleRecord[]
  commitments: CommitmentRecord[]
  onChanged: () => Promise<void>
}) {
  const { t } = useI18n()
  const [form, setForm] = useState({
    commitmentId: '',
    category: 'time' as FrictionCategory,
    impact: 'medium' as FrictionImpact,
    description: '',
  })
  const [submitting, setSubmitting] = useState(false)
  const [notice, setNotice] = useState<NoticeState>(null)

  const titles = new Map(commitments.map((commitment) => [commitment.id, commitment.title]))

  const create = async () => {
    if (!form.description.trim()) {
      setNotice({ tone: 'error', message: t('friction.errDescribe') })
      return
    }
    setSubmitting(true)
    setNotice(null)
    try {
      await sendAPI(
        new CreateFrictionAPI({
          commitmentId: form.commitmentId ? toCommitmentId(form.commitmentId) : null,
          category: form.category,
          description: form.description,
          impact: form.impact,
        }),
      )
      setForm((current) => ({ ...current, description: '' }))
      setNotice({ tone: 'success', message: t('friction.recorded') })
      await onChanged()
    } catch {
      setNotice({ tone: 'error', message: t('friction.errCreate') })
    } finally {
      setSubmitting(false)
    }
  }

  const resolve = async (id: FrictionObstacleId) => {
    setNotice(null)
    try {
      await sendAPI(new ResolveFrictionAPI(id))
      setNotice({ tone: 'success', message: t('friction.resolved') })
      await onChanged()
    } catch {
      setNotice({ tone: 'error', message: t('friction.errResolve') })
    }
  }

  return (
    <section className="space-y-4">
      <div>
        <h2 className="font-display text-xl text-ink">{t('friction.title')}</h2>
        <p className="mt-1 text-sm leading-relaxed text-soft">{t('friction.subtitle')}</p>
      </div>

      {notice && <Notice tone={notice.tone}>{notice.message}</Notice>}

      <div className="grid gap-4 md:grid-cols-3">
        <Card className="space-y-3">
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('friction.commitmentOptional')}</label>
            <select
              value={form.commitmentId}
              onChange={(event) => setForm((current) => ({ ...current, commitmentId: event.target.value }))}
              className={fieldClass}
            >
              <option value="">{t('friction.standalone')}</option>
              {commitments.map((commitment) => (
                <option key={commitment.id} value={commitment.id}>
                  {commitment.title}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('friction.category')}</label>
            <select
              value={form.category}
              onChange={(event) =>
                setForm((current) => ({ ...current, category: event.target.value as FrictionCategory }))
              }
              className={fieldClass}
            >
              {categories.map((category) => (
                <option key={category} value={category}>
                  {t(categoryKeys[category])}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('friction.impact')}</label>
            <select
              value={form.impact}
              onChange={(event) => setForm((current) => ({ ...current, impact: event.target.value as FrictionImpact }))}
              className={fieldClass}
            >
              {impacts.map((impact) => (
                <option key={impact} value={impact}>
                  {t(impactKeys[impact])}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-sm font-medium text-ink">{t('friction.description')}</label>
            <textarea
              value={form.description}
              onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
              rows={3}
              placeholder={t('friction.placeholder')}
              className={fieldClass}
            />
          </div>
          <Button variant="primary" disabled={submitting} onClick={() => void create()} className="w-full">
            {t('friction.record')}
          </Button>
        </Card>

        <div className="space-y-2 md:col-span-2">
          {obstacles.length === 0 ? (
            <EmptyState body={t('friction.empty')} />
          ) : (
            obstacles.map((obstacle) => (
              <div
                key={obstacle.id}
                className={`rounded-xl border border-line bg-surface p-4 ${obstacle.resolved ? 'opacity-60' : ''}`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge tone="clay">{t(categoryKeys[obstacle.category])}</Badge>
                      <Badge tone={impactTones[obstacle.impact]}>
                        {t('impact.badge', { impact: t(impactKeys[obstacle.impact]) })}
                      </Badge>
                      {obstacle.resolved && <Badge tone="green">{t('friction.resolvedBadge')}</Badge>}
                    </div>
                    <div className="mt-2 text-sm leading-relaxed text-ink">{obstacle.description}</div>
                    {obstacle.commitmentId && titles.has(obstacle.commitmentId) && (
                      <Link
                        to={`/commitments/${obstacle.commitmentId}`}
                        className="mt-1 inline-block text-xs text-clay underline-offset-2 hover:underline"
                      >
                        {titles.get(obstacle.commitmentId)}
                      </Link>
                    )}
                  </div>
                  {!obstacle.resolved && (
                    <Button size="sm" variant="success" onClick={() => void resolve(obstacle.id)} className="shrink-0">
                      {t('friction.resolve')}
                    </Button>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </section>
  )
}
