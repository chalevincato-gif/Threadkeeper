import { Link } from 'react-router-dom'
import { useI18n } from '@/system/i18n/useI18n'
import { useFocusReview } from '../hooks/useFocusReview'
import { useReviewTasks } from '../hooks/useReviewTasks'
import { ReviewCharts } from './ReviewCharts'
import { estimatePairs } from '../functions/reviewCharts'

const formatMinutes=(minutes:number,zh:boolean)=>{
  const rounded=Math.round(minutes)
  if(rounded<=0)return zh?'0 分钟':'0m'
  if(rounded<60)return zh?`${rounded} 分钟`:`${rounded}m`
  return `${(minutes/60).toFixed(1).replace(/\.0$/,'')}h`
}

export function FocusReviewPanel({weekStart,completed=0}:{weekStart:string;completed?:number}) {
  const {language}=useI18n(), zh=language==='zh', {data,error,retry}=useFocusReview(weekStart), {tasks,error:taskError}=useReviewTasks()
  if(error)return <div role="alert" className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-danger/30 bg-danger-soft px-5 py-4 text-sm">{zh?"无法加载学习记录，你的任务不受影响。":"Could not load study records. Your tasks are unchanged."} <button onClick={retry} className="rounded-lg border border-danger/30 px-3 py-1 text-xs text-danger hover:bg-surface">{zh?"重试":"Retry"}</button></div>
  if(!data)return <p role="status" className="text-soft">{zh?"正在整理本周记录…":"Gathering this week…"}</p>
  const upcoming=tasks?.filter(c=>!['completed','cancelled'].includes(c.status)).sort((a,b)=>(a.deadline??'9999').localeCompare(b.deadline??'9999')).slice(0,4)??[]
  const pairs=estimatePairs(data), estimated=pairs.reduce((sum,p)=>sum+p.estimatedMinutes!,0), actual=pairs.reduce((sum,p)=>sum+p.actualMinutes,0)
  const busiest=[...data.days].sort((a,b)=>b.focusMinutes-a.focusMinutes)[0]
  const metrics=[{label:zh?"完成任务":"Tasks completed",value:String(completed),hint:zh?"本周":"This period"}, {label:zh?"学习时间":"Total focus time",value:formatMinutes(data.totalMinutes,zh),hint:`${data.sessionCount} ${zh?"次学习":"sessions"}`},{label:zh?"记录 / 预计":"Recorded / estimated",value:pairs.length?`${Math.round(actual)} / ${estimated}m`:'—',hint:zh?"已完成且有记录的任务":"Completed, recorded tasks"},{label:zh?"未完成任务":"Unfinished tasks",value:tasks?String(tasks.filter(c=>!['completed','cancelled'].includes(c.status)).length):'—',hint:zh?"下一步，再进一步":"A little at a time"}]
  const accents=['bg-clay','bg-sage','bg-honey','bg-info']
  return <div className="space-y-6"><div className="grid grid-cols-2 gap-3 xl:grid-cols-4">{metrics.map((m,i)=><div key={m.label} className="relative overflow-hidden rounded-2xl border border-line/70 bg-surface p-5">
    <span aria-hidden className={`absolute inset-x-0 top-0 h-[3px] ${accents[i]}`}/>
    <p className="text-xs text-soft">{m.label}</p><p className="mt-3 font-display text-3xl tracking-tight">{m.value}</p><p className="mt-2 text-[11px] text-soft">{m.hint}</p></div>)}</div>
    <div className="rounded-xl bg-sage-soft/50 px-5 py-4 text-sm"><p>{data.totalMinutes>0?(zh?`这段时间，你记录了 ${formatMinutes(data.totalMinutes,zh)} 的学习。`:`You recorded ${formatMinutes(data.totalMinutes,zh)} of focus this period.`):(zh?"每一次专注都值得记录。新的一周，从一小步开始。":"Every little bit counts. Start with one small study session.")}</p>{busiest?.focusMinutes>0 && <p className="mt-1 text-xs text-soft">{new Intl.DateTimeFormat(zh?'zh-CN':'en-GB',{weekday:'long',timeZone:'UTC'}).format(new Date(`${busiest.date}T12:00:00Z`))} {zh?"是学习时间最多的一天。":"had your most recorded focus time."}</p>}</div>
    {taskError && <p role="alert" className="text-sm text-danger">{zh?"任务工作量暂时无法加载，请刷新页面。":"Task workload could not load. Refresh to retry."}</p>}
    <Link to="/insights" className="inline-block text-sm text-sage underline underline-offset-4">{zh?"看看长期学习规律与估时建议 →":"Explore longer-term study patterns and estimates →"}</Link>
    <ReviewCharts data={data} tasks={tasks}/>
    <section><h2 className="mb-3 text-lg font-semibold">{zh?"带入下一周":"Carry into next week"}</h2>{upcoming.map(c=><Link key={c.id} to={`/commitments/${c.id}`} className="flex justify-between gap-4 border-b border-line/60 py-3 text-sm"><span>{c.title}</span><span className="shrink-0 text-xs text-soft">{c.deadline??'—'}</span></Link>)}</section>
    <details className="border-t border-line pt-4"><summary className="text-sm text-soft">{zh?"详细记录":"Detailed records"}</summary><div className="mt-4 space-y-5 overflow-x-auto text-xs text-soft"><p>{zh?"专注记录不等于任务总用时。完成数来自真实完成记录（迁移 6 起保留，未回填）；重新打开或删除任务不会改写历史。":"Recorded focus is not total task duration. Completion counts use genuine events retained since migration 6, without backfill; reopening or deleting tasks preserves history."}</p><table className="w-full text-left"><caption className="mb-3 text-left font-semibold">{zh?"每日时间":"Daily time"}</caption><thead><tr>{(zh?['日期','学习分钟','活动分钟','空闲分钟']:['Date','Focus min','Calendar min','Free min']).map(h=><th className="py-2 pr-4" key={h}>{h}</th>)}</tr></thead><tbody>{data.days.map(d=><tr className="border-t border-line/50" key={d.date}><td className="py-2 pr-4">{d.date}</td><td>{d.focusMinutes.toFixed(1)}</td><td>{d.occupiedMinutes}</td><td>{d.availableMinutes}</td></tr>)}</tbody></table><table className="w-full text-left"><caption className="mb-3 text-left font-semibold">{zh?"累计任务用时":"Lifetime time by task"}</caption><thead><tr>{(zh?['任务','预计分钟','记录分钟','差值']:['Task','Estimated min','Recorded min','Difference']).map(h=><th className="py-2 pr-4" key={h}>{h}</th>)}</tr></thead><tbody>{data.commitments.map((c,i)=><tr className="border-t border-line/50" key={i}><td className="py-2 pr-4">{c.title}</td><td>{c.estimatedMinutes??'—'}</td><td>{c.actualMinutes.toFixed(1)}</td><td>{c.differenceMinutes?.toFixed(1)??'—'}</td></tr>)}</tbody></table><p>{zh?"四个周期的学习时间":"Four-period focus trend"}: {data.weeks.map(w=>`${w.startDate}: ${w.minutes.toFixed(1)}m`).join(' · ')}</p></div></details>
  </div>
}
