import { Link } from 'react-router-dom'
import { useI18n } from '@/system/i18n/useI18n'
import type { useDailyPlan } from '@/pages/Today/hooks/useDailyPlan'
import { dayOccurrences } from '@/pages/Schedule/functions/calendar'
import type { EventKind } from '@/objects/schedule/ScheduleEvent'

const kindStyles: Record<EventKind, string> = {
  class: 'bg-info-soft text-info',
  work: 'bg-clay-soft text-clay',
  appointment: 'bg-honey-soft text-honey',
  personal: 'bg-sage-soft text-sage',
}
const priorityStyles = { high: 'bg-clay-soft text-clay', medium: 'bg-honey-soft text-honey', low: 'bg-info-soft text-info' } as const

export function DailyOverview({ page }: { page: ReturnType<typeof useDailyPlan> }) {
  const { language, t } = useI18n()
  const zh = language === 'zh'
  if (page.state.status !== 'ready') return null
  const { tasks, schedule, availability, focusReview } = page.state.data
  const now = Date.parse(page.now)
  const todayFormat = (instant: string) => new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { timeZone: page.zone, hour: '2-digit', minute: '2-digit' }).format(new Date(instant))
  const occurrences = dayOccurrences(schedule, page.today, page.zone)
    .filter(item => item.occurrence.exception !== 'cancelled')
    .sort((a, b) => a.occurrence.interval.start.localeCompare(b.occurrence.interval.start))
  const open = tasks.filter(item => !['completed', 'cancelled'].includes(item.commitment.status))
  const completedToday = focusReview.days.find(d=>d.date===page.today)?.completedCommitmentIds??[]
  const dueToday = open.filter(item => item.commitment.deadline === page.today || item.commitment.nextActionDate === page.today)
  const deadlines = [...open].filter(item => item.commitment.deadline).sort((a, b) => a.commitment.deadline!.localeCompare(b.commitment.deadline!)).slice(0, 4)
  const nextFree = availability.current ?? availability.next
  const daysUntil = (date: string) => Math.round((Date.parse(`${date}T00:00:00Z`) - Date.parse(`${page.today}T00:00:00Z`)) / 86_400_000)
  const deadlineText = (date: string) => {
    const days = daysUntil(date)
    if (days === 0) return zh ? '今天' : 'Today'
    if (days === 1) return zh ? '明天' : 'Tomorrow'
    if (days < 0) return zh ? `已过期 ${Math.abs(days)} 天` : `${Math.abs(days)}d overdue`
    return zh ? `还有 ${days} 天` : `${days} days left`
  }
  const priorityLabel = (priority: keyof typeof priorityStyles) => zh ? ({ high: '高', medium: '中', low: '低' } as const)[priority] : priority

  return <div className="grid gap-5 lg:grid-cols-[minmax(0,1.4fr)_minmax(0,1fr)]">
    <section aria-labelledby="glance-heading" className="min-w-0 rounded-2xl border border-line bg-surface p-5 sm:p-6">
      <div className="mb-4 flex flex-wrap items-end justify-between gap-2">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{zh ? '今天' : 'Today'}</p>
          <h2 id="glance-heading" className="font-display text-xl">{zh ? '今日一览' : 'Today at a glance'}</h2>
        </div>
        <Link to="/schedule" className="text-xs text-clay underline underline-offset-4">{zh ? '打开日历 →' : 'Open calendar →'}</Link>
      </div>

      {occurrences.length === 0
        ? <p className="rounded-xl bg-muted/50 px-4 py-5 text-sm text-soft">{zh ? '今天没有安排。留一点空白给自己。' : 'No events today. A little room to breathe.'}</p>
        : <ol data-glance-timeline className="relative space-y-0 before:absolute before:bottom-2 before:left-[3.9rem] before:top-2 before:w-px before:bg-line">
            {occurrences.map(({ event, occurrence }) => {
              const start = Date.parse(occurrence.interval.start), end = Date.parse(occurrence.interval.end)
              const current = start <= now && end > now
              const past = end <= now
              return <li key={`${event.id}-${occurrence.interval.start}`} className={`relative flex gap-3 py-2.5 ${past ? 'opacity-55' : ''}`}>
                <span className="w-14 shrink-0 pt-0.5 text-right text-xs tabular-nums text-soft">{todayFormat(occurrence.interval.start)}</span>
                <span className={`relative z-10 mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${current ? 'bg-clay ring-2 ring-clay/30' : 'bg-line'}`} />
                <div className={`min-w-0 flex-1 rounded-lg px-2 py-1 ${current ? 'bg-clay-soft/45' : ''}`}>
                  <div className="flex flex-wrap items-center gap-2">
                    <p className="truncate text-sm font-semibold">{event.title}</p>
                    <span className={`rounded-full px-2 py-0.5 text-[10px] font-medium ${kindStyles[event.kind]}`}>{t(`schedule.${event.kind}`)}</span>
                    {current && <span className="rounded-full bg-clay px-2 py-0.5 text-[10px] font-semibold text-on-accent">{zh ? '现在' : 'Now'}</span>}
                  </div>
                  <p className="mt-0.5 text-[11px] text-soft">{todayFormat(occurrence.interval.start)}–{todayFormat(occurrence.interval.end)}</p>
                </div>
              </li>
            })}
          </ol>}

      <div className="mt-4 space-y-2 border-t border-line/70 pt-4">
        <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh ? '今天到期或下一步' : 'Due today / next step'}</p>
        {dueToday.length === 0
          ? <p className="text-sm text-soft">{zh ? '今天没有必须完成的任务。' : 'Nothing due today. You can work ahead or rest.'}</p>
          : dueToday.slice(0, 3).map(({ commitment }) => <Link key={commitment.id} to={`/commitments/${commitment.id}`} className="flex items-center gap-2 rounded-lg px-2 py-2 text-sm hover:bg-muted/60">
              <span className={`h-1.5 w-1.5 shrink-0 rounded-full ${commitment.priority === 'high' ? 'bg-clay' : commitment.priority === 'medium' ? 'bg-honey' : 'bg-sage'}`} />
              <span className="truncate">{commitment.title}</span>
            </Link>)}
      </div>

      {nextFree && <p className="mt-4 rounded-xl bg-sage-soft/55 px-4 py-2.5 text-xs text-sage">
        {zh ? '下个空闲时段' : 'Next free period'} · {todayFormat(nextFree.interval.start)}–{todayFormat(nextFree.interval.end)}
      </p>}
      {completedToday.length > 0 && <p className="mt-2 text-xs text-soft">{zh ? `今天已完成 ${completedToday.length} 项。` : `${completedToday.length} finished today.`}</p>}
    </section>

    <section aria-labelledby="deadlines-heading" className="min-w-0 rounded-2xl border border-line bg-surface p-5 sm:p-6">
      <div className="mb-4 flex items-end justify-between gap-2">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{zh ? '别忘了' : 'Keep an eye on'}</p>
          <h2 id="deadlines-heading" className="font-display text-xl">{zh ? '即将到期' : 'Upcoming deadlines'}</h2>
        </div>
        <Link to="/commitments" className="text-xs text-clay underline underline-offset-4">{zh ? '全部任务 →' : 'All tasks →'}</Link>
      </div>
      {deadlines.length === 0
        ? <p className="rounded-xl bg-muted/50 px-4 py-5 text-sm text-soft">{zh ? '暂时没有设定截止日期的任务。' : 'No deadlines set right now.'}</p>
        : <ul className="space-y-1">
            {deadlines.map(({ commitment }) => <li key={commitment.id}>
              <Link to={`/commitments/${commitment.id}`} className="flex items-start gap-3 rounded-xl px-2 py-3 transition hover:bg-muted/60">
                <span className={`mt-0.5 rounded-full px-2 py-0.5 text-[10px] font-semibold ${priorityStyles[commitment.priority]}`}>{priorityLabel(commitment.priority)}</span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-medium">{commitment.title}</span>
                  <span className="mt-0.5 block text-[11px] text-soft">{deadlineText(commitment.deadline!)} · {commitment.deadline}</span>
                </span>
              </Link>
            </li>)}
          </ul>}
      {page.state.status === 'ready' && <p className="mt-4 text-[11px] text-soft">{zh ? `今日专注 ${Math.round(page.state.data.focusMinutes)} 分钟。` : `${Math.round(page.state.data.focusMinutes)} min focused today.`}</p>}
    </section>
  </div>
}
