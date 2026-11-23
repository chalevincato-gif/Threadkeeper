import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { GetTimelineAPI } from '@/apis/commitments/GetTimelineAPI'
import { Badge } from '@/components/ui/Badge'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { RiskBadge } from '@/components/ui/RiskBadge'
import { sendAPI } from '@/system/api/sendAPI'
import { useLocalClock } from '@/system/time/useLocalClock'
import { useI18n } from '@/system/i18n/useI18n'
import type { MessageKey } from '@/system/i18n/messages'
import type { TimelineEntry } from '@/objects/commitments/TimelineEntry'
import type { TimelineEntryKind } from '@/objects/commitments/TimelineEntryKind'

type PageState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; entries: TimelineEntry[] }

const kindKeys: Record<TimelineEntryKind, MessageKey> = {
  deadline: 'timeline.kind.deadline',
  nextaction: 'timeline.kind.nextaction',
  followup: 'timeline.kind.followup',
}

function groupByDate(entries: TimelineEntry[]) {
  const groups = entries.reduce<Record<string, TimelineEntry[]>>((result, entry) => ({
    ...result, [entry.date]: [...(result[entry.date] ?? []), entry],
  }), {})
  return Object.entries(groups).map(([date, groupEntries]) => ({ date, entries: groupEntries }))
}

export default function Timeline() {
  const { t } = useI18n()
  const clock = useLocalClock()
  const today = clock?.date ?? ''
  const [state, setState] = useState<PageState>({ status: 'loading' })

  const load = useCallback(async () => {
    try {
      const response = await sendAPI(new GetTimelineAPI())
      setState({ status: 'ready', entries: response.entries })
    } catch {
      setState({ status: 'error', message: t('err.loadTimeline') })
    }
  }, [t])

  useEffect(() => {
    void load()
  }, [load])

  if (state.status === 'loading') return <div className="text-soft">{t('common.loading')}</div>
  if (state.status === 'error')
    return (
      <div className="space-y-4">
        <PageHeader title={t('timeline.title')} />
        <Notice tone="error">{state.message}</Notice>
      </div>
    )

  const groups = groupByDate(state.entries)

  return (
    <div className="space-y-6">
      <PageHeader title={t('timeline.title')} subtitle={t('timeline.subtitle')} />

      {groups.length === 0 ? (
        <EmptyState mascot="calm" body={t('timeline.empty')} />
      ) : (
        <div className="space-y-6">
          {groups.map((group) => {
            const isPast = group.date < today
            return (
              <section key={group.date}>
                <div className="mb-2 flex items-center gap-2">
                  <h2 className="font-display text-lg text-ink">{group.date}</h2>
                  {isPast && <Badge tone="gray">{t('timeline.past')}</Badge>}
                </div>
                <div className="space-y-2">
                  {group.entries.map((entry, index) => (
                    <Link
                      key={`${entry.commitmentId}-${entry.kind}-${index}`}
                      to={`/commitments/${entry.commitmentId}`}
                      className="flex items-center justify-between gap-3 rounded-xl border border-line bg-surface p-4 transition-colors hover:border-clay/50 hover:bg-clay-soft/20"
                    >
                      <div className="min-w-0">
                        <div className="flex flex-wrap items-center gap-2">
                          <Badge tone={entry.kind === 'deadline' ? 'amber' : entry.kind === 'followup' ? 'clay' : 'gray'}>
                            {t(kindKeys[entry.kind])}
                          </Badge>
                          <span className="font-medium text-ink">{entry.commitmentTitle}</span>
                        </div>
                        {entry.detail && <div className="mt-1 text-sm text-soft">{entry.detail}</div>}
                      </div>
                      <RiskBadge level={entry.riskLevel} />
                    </Link>
                  ))}
                </div>
              </section>
            )
          })}
        </div>
      )}
    </div>
  )
}
