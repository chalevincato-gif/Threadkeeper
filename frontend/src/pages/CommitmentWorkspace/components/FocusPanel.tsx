import { Icon } from '@/components/ui/Icon'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import { useI18n } from '@/system/i18n/useI18n'
import { useFocusSessions } from '../hooks/useFocusSessions'
import { StartFocusSessionAPI } from '@/apis/focus/StartFocusSessionAPI'
import { PauseFocusSessionAPI } from '@/apis/focus/PauseFocusSessionAPI'
import { ResumeFocusSessionAPI } from '@/apis/focus/ResumeFocusSessionAPI'
import { CompleteFocusSessionAPI } from '@/apis/focus/CompleteFocusSessionAPI'
import { SessionClock } from '@/components/ui/SessionClock'
import { Button } from '@/components/ui/Button'
export function FocusPanel({commitment}:{commitment:CommitmentRecord}) {
  const {language}=useI18n(), zh=language==='zh', focus=useFocusSessions(commitment.id)
  const active=focus.sessions.filter(s=>s.status!=='completed'), estimate=commitment.estimatedMinutes
  return <section className="space-y-5 rounded-2xl bg-surface p-6 sm:p-8">
    <div className="flex flex-wrap items-center justify-between gap-3"><h2 className="text-sm font-semibold text-clay">{zh?"学习时间":"Your study session"}</h2><span className="text-xs text-soft">{zh?"预计用时":"Estimated time"} · {estimate??'—'} {zh?"分钟":"min"}</span></div>
    {focus.loading && <p role="status">{zh?"正在恢复学习记录…":"Restoring your sessions…"}</p>}
    {focus.error && <p role="alert" className="text-sm text-danger">{zh?"未能更新学习记录，请重试。":"Could not update your session. Try again."}</p>}
    {active.length===0 && <div className="flex flex-wrap items-center justify-between gap-6"><div><SessionClock seconds={focus.actualSeconds} running={false}/><p className="mt-3 text-xs text-soft">{zh?"此任务累计学习时间":"Total recorded time on this task"}</p></div><Button variant="primary" disabled={focus.busy||focus.loading||commitment.status!=='active'} onClick={()=>focus.run(()=>new StartFocusSessionAPI(commitment.id).send())}><Icon name="play" className="h-4 w-4"/> {zh?"开始学习":"Start focus"}</Button></div>}
    {active.map(session=><div key={session.id} className="space-y-4"><p className="text-xs text-soft">{session.status==='running'?(zh?"正在学习":"In progress"):(zh?"已暂停，准备好后继续":"Paused. Pick up when you’re ready.")}</p><SessionClock seconds={session.actualSeconds} measuredAt={session.measuredAt} running={session.status==='running'}/><div className="flex flex-wrap gap-2"><Button disabled={focus.busy} onClick={()=>focus.run(()=>session.status==='running'?new PauseFocusSessionAPI(session.id).send():new ResumeFocusSessionAPI(session.id).send())}>{session.status==='running'?(zh?"暂停":"Pause"):(zh?"继续":"Resume")}</Button><Button variant="primary" disabled={focus.busy} onClick={()=>focus.run(()=>new CompleteFocusSessionAPI(session.id).send())}>{zh?"结束学习":"Finish session"}</Button></div></div>)}
    {estimate!=null && <div><div className="mb-2 flex justify-between text-xs text-soft"><span>{zh?"已记录":"Time spent"} · {Math.round(focus.actualSeconds/60)} {zh?"分钟":"min"}</span><span>{estimate} {zh?"分钟预计":"min estimated"}</span></div><progress aria-label={zh?"已用时间与预计时间":"Time spent versus estimate"} className="h-2 w-full accent-sage" value={Math.min(focus.actualSeconds/60,estimate)} max={estimate}/></div>}
    <details className="border-t border-line/60 pt-3 text-xs text-soft"><summary>{zh?"学习记录":"Session history"} · {focus.sessions.length}</summary><div className="mt-3 divide-y divide-line/60">{focus.sessions.map(s=><div key={s.id} className="flex flex-wrap justify-between gap-2 py-2"><span>{new Date(s.startedAt).toLocaleString(zh?'zh-CN':'en-GB')} · {s.status==='completed'?(zh?"已结束":"Finished"):s.status==='running'?(zh?"进行中":"Running"):(zh?"已暂停":"Paused")}</span><span>{(s.actualSeconds/60).toFixed(1)} {zh?"分钟":"min"}</span></div>)}</div></details>
  </section>
}
