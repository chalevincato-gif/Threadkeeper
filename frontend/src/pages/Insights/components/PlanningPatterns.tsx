import { Link } from 'react-router-dom'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
import { copy } from '../objects/copy'
export function PlanningPatterns({data,zh}:{data:StudyIntelligenceResponse;zh:boolean}){
 const c=copy[zh?'zh':'en']
 return <section className="space-y-4 rounded-3xl border border-line bg-surface p-5 sm:p-6"><h2 className="font-display text-2xl">{c.plans}</h2><p className="text-sm text-soft">{c.planningHint}</p><p className="text-xs text-soft">{c.since}: {data.evidenceSince?new Intl.DateTimeFormat(zh?'zh-CN':'en-GB',{dateStyle:'medium',timeZone:data.zoneId}).format(new Date(data.evidenceSince)):'—'}</p>
  <p className="text-xs text-soft">{zh?'临近截止的判断使用首次专注前可用的截止日期快照，否则使用当前任务截止日期；并非官方提交时间的历史证明。':'Late-start comparisons use a deadline snapshot available before first focus, otherwise the current task deadline. They do not establish the historical official submission cutoff.'}</p>
  {!data.obstacles.length?<p className="text-sm">{c.noChanges}</p>:<div className="grid gap-3 md:grid-cols-2">{data.obstacles.map(task=><article data-study-obstacle key={task.commitmentId} className="space-y-2 rounded-2xl bg-muted/40 p-4"><Link to={'/commitments/'+task.commitmentId} className="break-words text-sm font-semibold underline">{task.title}</Link>{task.postponements>=2&&<p className="text-sm">{task.postponements} {c.postponed}</p>}{task.lateStart&&<p className="text-xs text-soft">{c.late} · {c.firstFocus}: {task.firstFocusDate} · {c.deadline}: {task.deadline}</p>}{task.blocked&&<p className="text-xs text-clay">{c.blocked}{task.blockers.length?' · '+c.blockers+': '+task.blockers.join(', '):''}</p>}{task.overEstimate&&<p className="text-xs text-clay">{c.over}</p>}</article>)}</div>}
 </section>
}
