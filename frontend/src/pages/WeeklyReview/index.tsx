import { useWeeklyReview } from './hooks/useWeeklyReview'
import { FocusReviewPanel } from './components/FocusReviewPanel'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader, SectionTitle } from '@/components/ui/PageHeader'
import { useI18n } from '@/system/i18n/useI18n'
import { useServerText } from '@/system/i18n/serverText'

export default function WeeklyReview() {
  const { t, language } = useI18n()
  const st = useServerText()
  const state = useWeeklyReview(t('err.loadReview'))

  if (state.status === 'loading') return <div className="text-soft">{t('common.loading')}</div>
  if (state.status === 'error')
    return (
      <div className="space-y-4">
        <PageHeader title={t('review.title')} />
        <Notice tone="error">{state.message}</Notice>
        <button onClick={state.retry}>{t('schedule.retry')}</button>
      </div>
    )

  const { data } = state

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-3 border-b border-line/70 pb-5">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language==='zh'?'慢下来，看一看':'Pause and look back'}</p>
          <h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('review.title')}</h1>
          <p className="cozy-hand mt-1.5 text-sm text-soft">{t('review.subtitle', { start: data.weekStart, end: data.weekEnd })}</p>
        </div>
      </header>

      <FocusReviewPanel weekStart={data.weekStart} completed={data.commitmentsCompleted}/>
      <details className="group rounded-2xl border border-line/70 bg-surface px-5 py-4"><summary className="cursor-pointer text-sm text-soft transition-colors hover:text-clay">{language==='zh'?"更多回顾细节":"More review details"}</summary><div className="mt-5">
      <dl className="mb-5 grid grid-cols-2 gap-4 text-sm sm:grid-cols-3">{([
        ['review.created',data.commitmentsCreated],['review.atRisk',data.atRiskNow],['review.overdue',data.overdueFollowUps],
        ['review.obstacles',data.obstaclesRecorded],['review.planB',data.planBFilled],['review.whatIf',data.whatIfComparisons],
      ] as const).map(([key,value])=><div key={key}><dt className="text-xs text-soft">{t(key)}</dt><dd className="mt-1 font-semibold">{value}</dd></div>)}</dl>
      <section className="rounded-2xl border border-line/70 bg-surface p-5">
        <SectionTitle>{t('review.prompts')}</SectionTitle>
        {data.reviewPrompts.length === 0 ? (
          <EmptyState mascot="happy" body={t('review.emptyPrompts')} />
        ) : (
          <ul className="space-y-2">
            {data.reviewPrompts.map((prompt, index) => (
              <li
                key={index}
                className="flex gap-3 rounded-xl border border-line/70 bg-muted/25 p-4 text-sm leading-relaxed text-ink"
              >
                <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-clay-soft text-[11px] font-semibold text-clay">
                  {index + 1}
                </span>
                <span>{st(prompt)}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
      </div></details>
    </div>
  )
}
