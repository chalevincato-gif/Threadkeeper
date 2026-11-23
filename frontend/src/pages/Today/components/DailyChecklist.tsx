import { Icon } from '@/components/ui/Icon'
import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { CompleteCommitmentAPI } from '@/apis/commitments/CompleteCommitmentAPI'
import { UpdateCommitmentAPI } from '@/apis/commitments/UpdateCommitmentAPI'
import { Modal } from '@/components/ui/Modal'
import { Button } from '@/components/ui/Button'
import { StatusBadge } from '@/components/ui/StatusBadge'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { useDailyPlan } from '../hooks/useDailyPlan'
import type { useRecommendation } from '@/pages/Dashboard/hooks/useRecommendation'
import { dayOccurrences, categoryClasses } from '@/pages/Schedule/functions/calendar'
import { useI18n } from '@/system/i18n/useI18n'

export function DailyChecklist({ page, focus }: { page: ReturnType<typeof useDailyPlan>; focus: ReturnType<typeof useRecommendation> }) {
  const { language, t } = useI18n(), zh = language === 'zh'
  const [busy, setBusy] = useState(false), [error, setError] = useState(false)
  const lock = useRef(false)
  const [reschedule, setReschedule] = useState<CommitmentRecord | null>(null), [date, setDate] = useState('')
  if (page.state.status !== 'ready') return null
  const { tasks, schedule, focusReview } = page.state.data
  const now = Date.parse(page.now)
  const relevant = tasks.filter(({ commitment: c }) => !['cancelled', 'completed'].includes(c.status) && ((c.deadline != null && c.deadline <= page.today) || c.nextActionDate === page.today || c.id === focus.data?.recommended?.commitment.id))
  const completedIds = focusReview.days.find(d=>d.date===page.today)?.completedCommitmentIds??[]
  const complete = tasks.filter(({ commitment: c }) => completedIds.includes(c.id))
  const events = dayOccurrences(schedule, page.today, page.zone)
  const format = (instant: string) => new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { timeZone: page.zone, hour: '2-digit', minute: '2-digit' }).format(new Date(instant))
  const dotColors = { class: 'bg-info', work: 'bg-clay', appointment: 'bg-honey', personal: 'bg-sage' } as const
  const run = (action: () => Promise<unknown>) => {
    if (lock.current) return
    lock.current = true; setBusy(true); setError(false)
    void action().then(() => { setReschedule(null) }, () => setError(true)).finally(() => { lock.current = false; setBusy(false) })
  }
  return <div className="space-y-8">
    {error && <p role="alert" className="text-sm text-danger">{zh ? '未能保存，请重试。' : 'Could not save. Please try again.'}</p>}

    <section aria-labelledby="today-timeline">
      <div className="mb-3 flex items-end justify-between gap-2">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh ? '时间线' : 'Timeline'}</p>
          <h2 id="today-timeline" className="font-display text-xl">{zh ? '今天的安排' : 'Your day, in order'}</h2>
        </div>
        <Link to="/schedule" className="text-xs text-clay underline underline-offset-4">{zh ? '日历 →' : 'Calendar →'}</Link>
      </div>
      {events.length === 0
        ? <div className="flex items-center gap-4 rounded-2xl border border-line bg-surface px-5 py-6">
            <Mascot mood="calm" className="h-14 w-14 shrink-0" />
            <div>
              <p className="font-display text-lg">{zh ? '今天没有固定活动。' : 'No fixed activities today.'}</p>
              <p className="mt-1 text-sm text-soft">{zh ? '按自己的节奏来，留一点空白也很好。' : 'Set your own pace. A little empty space is fine.'}</p>
            </div>
          </div>
        : <ol data-today-timeline className="relative space-y-1 rounded-2xl border border-line bg-surface p-4 before:absolute before:bottom-5 before:left-[4.4rem] before:top-5 before:w-px before:bg-line sm:p-5">
            {events.map(({ event, occurrence }) => {
              const start = Date.parse(occurrence.interval.start), end = Date.parse(occurrence.interval.end)
              const current = start <= now && end > now
              const past = end <= now
              const cancelled = occurrence.exception === 'cancelled'
              return <li key={`${event.id}-${occurrence.originalDate ?? occurrence.interval.start}`}>
                <Link to="/schedule" className={`relative flex items-start gap-3 rounded-xl px-2 py-3 transition ${current ? 'bg-clay-soft/40' : 'hover:bg-muted/50'} ${past && !current ? 'opacity-55' : ''}`}>
                  <span className="w-14 shrink-0 pt-0.5 text-right text-xs tabular-nums text-soft">{format(occurrence.interval.start)}</span>
                  <span className={`relative z-10 mt-1 h-2.5 w-2.5 shrink-0 rounded-full ${dotColors[event.kind]}`} />
                  <span className="min-w-0 flex-1">
                    <span className="flex flex-wrap items-center gap-2">
                      <span className={`truncate text-sm font-semibold ${cancelled ? 'line-through opacity-60' : ''}`}>{event.title}</span>
                      <span className={`rounded-full border px-2 py-0.5 text-[10px] ${categoryClasses[event.kind]}`}>{t(`schedule.${event.kind}`)}</span>
                      {current && <span className="rounded-full bg-clay px-2 py-0.5 text-[10px] font-semibold text-on-accent">{zh ? '现在' : 'Now'}</span>}
                      {cancelled && <span className="rounded-full bg-muted px-2 py-0.5 text-[10px] text-soft">{zh ? '已取消' : 'Cancelled'}</span>}
                    </span>
                    <span className="mt-0.5 block text-[11px] text-soft">{format(occurrence.interval.start)}–{format(occurrence.interval.end)} · {Math.round((end - start) / 60000)} {zh ? '分钟' : 'min'}</span>
                  </span>
                </Link>
              </li>
            })}
          </ol>}
    </section>

    <section aria-labelledby="today-tasks">
      <div className="mb-3">
        <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh ? '灵活安排' : 'Flexible'}</p>
        <h2 id="today-tasks" className="font-display text-xl">{zh ? '今天可以推进的事' : 'Tasks to fit around your day'}</h2>
        <p className="mt-1 text-sm text-soft">{zh ? '没有固定开始时间，有空的时候挑一件就好。' : 'No fixed start time. Pick one when you have a moment.'}</p>
      </div>

      {relevant.length === 0
        ? <div className="flex items-center gap-4 rounded-2xl border border-line bg-surface px-5 py-6">
            <Mascot mood="sleepy" className="h-14 w-14 shrink-0" />
            <div>
              <p className="font-display text-lg">{zh ? '今天没有要追赶的事。' : 'Nothing to chase today.'}</p>
              <p className="mt-1 text-sm text-soft">{zh ? '可以提前看看，也可以真的休息。' : 'You can look ahead, or genuinely rest.'} <Link to="/commitments" className="text-clay underline underline-offset-4">{zh ? '查看所有任务' : 'Browse tasks'}</Link></p>
            </div>
          </div>
        : <ul className="space-y-2">
            {relevant.map(({ commitment: c }) => <li key={c.id} className="flex flex-wrap items-center gap-3 rounded-xl border border-line bg-surface p-3 pl-4 transition hover:border-clay/30"
              style={{ borderLeftWidth: 3, borderLeftColor: c.priority === 'high' ? 'var(--tk-clay)' : c.priority === 'medium' ? 'var(--tk-honey)' : 'var(--tk-sage)' }}>
              <button aria-label={`${zh ? '完成' : 'Complete'} ${c.title}`} disabled={busy} onClick={() => run(() => new CompleteCommitmentAPI(c.id).send())}
                className="group h-6 w-6 shrink-0 rounded-full border border-soft/40 transition hover:border-sage hover:bg-sage-soft active:scale-90" />
              <Link to={`/commitments/${c.id}`} className="min-w-0 flex-1">
                <p className="font-medium leading-snug">{c.title}</p>
                <div className="mt-1 flex flex-wrap gap-x-3 text-[11px] text-soft">
                  <span>{c.estimatedMinutes ?? '—'} {zh ? '分钟' : 'min'}</span>
                  <span>{zh ? '截止' : 'Due'} {c.deadline ?? '—'}</span>
                  {c.nextAction && <span className="truncate">{zh ? '下一步' : 'Next'} · {c.nextAction}</span>}
                </div>
              </Link>
              <StatusBadge status={c.status} />
              <div className="flex gap-1.5">
                <Button size="sm" disabled={focus.busy || c.status !== 'active'} onClick={() => focus.start(c.id)}><Icon name="play" className="h-4 w-4" /> {zh ? '学习' : 'Focus'}</Button>
                <Button size="sm" variant="ghost" onClick={() => { setReschedule(c); setDate(c.nextActionDate ?? page.today) }}>{zh ? '改期' : 'Reschedule'}</Button>
              </div>
            </li>)}
          </ul>}
    </section>

    <details className="rounded-xl border border-line/70 bg-surface/70 px-4 py-3">
      <summary className="text-sm text-soft">{zh ? '今日已完成' : 'Completed today'} · {completedIds.length}</summary>
      <p className="mt-2 text-xs text-soft">{zh?'基于真实完成记录；重新打开或删除任务不会改写历史。':'Based on recorded completions; reopening or deleting a task preserves history.'}</p>
      <div className="mt-2">{complete.map(({ commitment: c }) => <Link key={c.id} to={`/commitments/${c.id}`} className={`flex items-center justify-between gap-2 py-2 text-sm text-soft ${c.status==='completed'?'line-through':''}`}>✓ {c.title}<StatusBadge status={c.status}/></Link>)}</div>
      {completedIds.length>complete.length&&<p className="text-xs text-soft">{zh?'部分已删除任务的完成记录仍保留。':'Completion history also includes tasks since deleted.'}</p>}
      {completedIds.length === 0 && <p className="py-2 text-xs text-soft">{zh ? '完成第一件小事后，它会出现在这里。' : 'Finish one small thing and it will show up here.'}</p>}
    </details>

    {reschedule && <Modal title={zh ? '安排到另一天' : 'Move to another day'} onClose={() => { if (!busy) setReschedule(null) }}>
      <p className="mb-4 font-medium">{reschedule.title}</p>
      <form onSubmit={e => { e.preventDefault(); run(() => new UpdateCommitmentAPI({ ...reschedule, nextActionDate: date }).send()) }}>
        <label className="block text-sm">{zh ? '计划日期（不更改截止日期）' : 'Plan for (keeps the deadline)'}<input type="date" required value={date} onChange={e => setDate(e.target.value)} className="mt-2 block rounded-lg border border-line p-2" /></label>
        <Button type="submit" variant="primary" disabled={busy} className="mt-5">{zh ? '保存' : 'Save'}</Button>
      </form>
    </Modal>}
  </div>
}
