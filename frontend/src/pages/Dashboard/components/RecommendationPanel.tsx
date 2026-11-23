import { recommendationSummary } from '../functions/recommendationSummary'
import { Icon } from '@/components/ui/Icon'
import { Link } from 'react-router-dom'
import type { useRecommendation } from '../hooks/useRecommendation'
import { useI18n } from '@/system/i18n/useI18n'
import { planningText } from '../functions/planningText'
import { SessionClock } from '@/components/ui/SessionClock'
import { Button } from '@/components/ui/Button'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { loadWorkingWindow } from '@/system/time/WorkingWindow'

export function RecommendationPanel({ page }: { page: ReturnType<typeof useRecommendation> }) {
  const { language } = useI18n(), zh = language === 'zh'
  const candidate = page.data?.recommended, zone = loadWorkingWindow().zone
  const format = (instant: string) => new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { timeZone: zone, hour: '2-digit', minute: '2-digit', month: 'short', day: 'numeric' }).format(new Date(instant))
  return <section aria-label={zh ? '你的当前专注' : 'Your focus now'} className="relative overflow-hidden rounded-2xl border border-line bg-surface p-5 sm:p-6">

    <div className="relative mb-4 flex flex-wrap items-center justify-between gap-2">
      <div>
        <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{zh ? '此刻' : 'Right now'}</p>
        <h2 className="font-display text-xl">{zh ? '你的当前专注' : 'Your focus now'}</h2>
      </div>
      <div className="flex items-center gap-2">
        <button aria-label={zh ? '刷新建议' : 'Refresh recommendation'} disabled={page.busy} onClick={() => void page.refresh()} className="rounded-lg px-2 py-1 text-sm text-soft transition hover:bg-muted">↻</button>
      </div>
    </div>

    {page.error && <p role="alert" className="relative mb-3 text-sm text-danger">{zh ? '暂时无法更新，请重试。' : 'Could not update. Please try again.'}</p>}

    {page.sessions.length > 0
      ? <div className="relative space-y-4">{page.sessions.map(session => <div key={session.id} className="rounded-xl border border-line/70 bg-muted/30 p-4">
          <div className="flex items-center gap-2 text-xs text-soft"><span className={`h-2 w-2 rounded-full ${session.status === 'running' ? 'bg-sage' : 'bg-honey'}`} />{session.status === 'running' ? (zh ? '正在学习' : 'Study session in progress') : (zh ? '已暂停' : 'Study session paused')}</div>
          <h3 className="mt-2 font-display text-xl">{session.commitmentTitleSnapshot}</h3>
          <div className="my-3"><SessionClock seconds={session.actualSeconds} measuredAt={session.measuredAt} running={session.status === 'running'} /></div>
          <div className="flex flex-wrap gap-2">
            <Button disabled={page.busy} onClick={() => page.transition(session.id, session.status === 'running' ? 'pause' : 'resume')}>{session.status === 'running' ? (zh ? '暂停' : 'Pause') : (zh ? '继续' : 'Resume')}</Button>
            <Button variant="primary" disabled={page.busy} onClick={() => page.transition(session.id, 'complete')}>{zh ? '结束学习' : 'Finish session'}</Button>
            {session.commitmentId && <Link to={`/commitments/${session.commitmentId}`} className="px-2 py-2 text-sm text-soft">{zh ? '任务详情 →' : 'Task details →'}</Link>}
          </div>
        </div>)}</div>
      : candidate
        ? <div className="relative grid items-center gap-6 sm:grid-cols-[1fr_auto]">
            <div className="min-w-0">
              <Link to={`/commitments/${candidate.commitment.id}`} className="font-display text-2xl leading-snug tracking-tight hover:text-clay sm:text-3xl">{candidate.commitment.title}</Link>
              <p className="mt-2 text-sm leading-relaxed text-soft">{recommendationSummary(candidate, language)}</p>
              <div className="mt-4 flex flex-wrap gap-2 text-[11px] text-soft">
                <span className="rounded-full bg-sage-soft/70 px-3 py-1 text-sage">{candidate.suggestedMinutes} {zh ? '分钟专注' : 'min focus'}</span>
                <span className="rounded-full bg-muted px-3 py-1">{zh ? '截止' : 'Due'} {candidate.commitment.deadline ?? (zh ? '未设置' : 'Not set')}</span>
                {page.data?.slot && <span className="rounded-full bg-muted px-3 py-1">{page.data.availableMinutes} {zh ? '分钟空闲' : 'min free'} · {format(page.data.slot.interval.start)}</span>}
              </div>
            </div>
            <Button variant="primary" disabled={page.busy || !page.data?.slot || Date.parse(page.data.slot.interval.start) > page.now} onClick={() => page.start(candidate.commitment.id)} className="px-6 py-3">
              <Icon name="play" className="h-4 w-4" /> {zh ? '开始学习' : 'Start focus'}
            </Button>
          </div>
        : <div className="relative flex flex-wrap items-center gap-4">
            <Mascot mood="sleepy" className="h-16 w-16 shrink-0" />
            <div className="min-w-0">
              <h3 className="font-display text-xl">{zh ? '给自己留点空间。' : 'A little breathing room.'}</h3>
              <p role={!page.data&&!page.error?'status':undefined} className="mt-1 text-sm text-soft">{page.busy ? (zh ? '正在查看你的安排…' : 'Checking your day…') : page.error ? (zh?'点击刷新建议以重试。':'Refresh the recommendation to retry.') : page.data?.messages[0] ? planningText(page.data.messages[0], language) : (zh ? '添加任务后，这里会给你一个合适的起点。' : 'Add a task to find a good place to start.')}</p>
              <Link to="/inbox" className="mt-3 inline-block text-sm font-medium text-clay">{zh ? '+ 添加任务' : '+ Add a task'}</Link>
            </div>
          </div>}

    {page.data && <details className="relative mt-5 border-t border-line/60 pt-3 text-xs text-soft">
      <summary>{zh ? '为什么这样建议？' : 'Why this suggestion?'}</summary>
      <div className="mt-3 space-y-2">
        {candidate?.reasons.slice(1).map(reason => <p key={reason}>{planningText(reason, language)}</p>)}
        {page.data.messages.map(message => <p key={message}>{planningText(message, language)}</p>)}
        {page.data.alternatives.map(alternative => <Link key={alternative.commitment.id} to={`/commitments/${alternative.commitment.id}`} className="block hover:text-clay">{alternative.commitment.title} · {alternative.suggestedMinutes} {zh ? '分钟' : 'min'}</Link>)}
      </div>
    </details>}
  </section>
}
