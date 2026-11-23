import { Link } from 'react-router-dom'
import type { RescuePage } from '../hooks/useRescue'
import { copy } from '../objects/copy'
import { Button } from '@/components/ui/Button'
import { dependencyChains } from '../functions/dependencyChains'
export function RecoveryTimeline({page,zh}:{page:RescuePage;zh:boolean}) {
 const c=copy[zh?'zh':'en'],data=page.data!,plan=data.strategies.find(p=>p.strategy===page.strategy)!.forecast
 const total=(date:string,original:boolean)=>(original?data.original.allocations:page.allocations).filter(a=>a.date===date).reduce((n,a)=>n+a.minutes,0)
 const open=data.commitments.filter(t=>plan.tasks.some(r=>r.commitmentId===t.id))
 return <>
 <section className="space-y-4 rounded-2xl border border-line bg-surface p-5"><h2 className="text-xl font-semibold">{c.comparison}</h2><p className="text-xs text-soft">{c.original} · {c.revised} / {c.capacity} ({c.minutes})</p>
  <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">{plan.days.map(day=>{const before=total(day.date,true),after=total(day.date,false),originalCapacity=data.original.days.find(d=>d.date===day.date)?.capacityMinutes??0,max=Math.max(1,before,after,day.capacityMinutes,originalCapacity);return <article key={day.date} className="space-y-2 rounded-xl bg-muted/40 p-3"><p className="flex justify-between gap-2 text-xs"><span>{day.date}</span><span className={after>day.capacityMinutes?'text-danger':'text-soft'}>{before}/{originalCapacity} → {after}/{day.capacityMinutes}m</span></p><meter aria-label={c.original+' '+day.date} value={before} min={0} max={max} className="block h-2 w-full accent-info"/><meter aria-label={c.revised+' '+day.date} value={after} min={0} max={max} className="block h-2 w-full accent-clay"/></article>})}</div>
 </section>
 <section className="space-y-4 rounded-2xl border border-line bg-surface p-5"><h2 className="text-xl font-semibold">{c.timeline}</h2>
  {!page.allocations.length&&<p>{c.noAllocations}</p>}
  <fieldset disabled={page.busy} className="space-y-3">{page.allocations.map((a,index)=><div key={index} data-allocation className="grid items-end gap-3 rounded-xl bg-muted/40 p-3 sm:grid-cols-[1fr_10rem_6rem_auto]"><Link to={'/commitments/'+a.commitmentId} className="min-w-0 break-words text-sm underline">{data.commitments.find(t=>t.id===a.commitmentId)?.title}</Link><label className="text-xs">{c.date}<input aria-label={c.date+' '+index} type="date" value={a.date} min={plan.days[0]?.date} max={plan.days.at(-1)?.date} onChange={e=>page.setAllocations(page.allocations.map((item,i)=>i===index?{...item,date:e.target.value}:item))} className="mt-1 w-full rounded-lg border border-line bg-surface p-2"/></label><label className="text-xs">{c.minutes}<input aria-label={c.minutes+' '+index} type="number" min={1} max={720} value={a.minutes} onChange={e=>page.setAllocations(page.allocations.map((item,i)=>i===index?{...item,minutes:Number(e.target.value)}:item))} className="mt-1 w-full rounded-lg border border-line bg-surface p-2"/></label><Button onClick={()=>page.setAllocations(page.allocations.filter((_,i)=>i!==index))}>{c.remove}</Button></div>)}
  <label className="block text-sm">{c.add}<select aria-label={c.addTask} value="" onChange={e=>{const task=open.find(t=>t.id===e.target.value);if(task)page.setAllocations([...page.allocations,{commitmentId:task.id,date:plan.days[0].date,minutes:15}])}} className="ml-3 max-w-full rounded-lg border border-line bg-surface p-2"><option value="">{c.addTask}</option>{open.map(t=><option key={t.id} value={t.id}>{t.title}</option>)}</select></label>
  <Button variant="primary" disabled={!page.allocations.length} onClick={page.prepare}>{c.prepare}</Button></fieldset>
 </section>
 <section className="space-y-3 rounded-2xl border border-line bg-surface p-5"><h2 className="text-xl font-semibold">{c.risk}</h2><p className="text-sm text-soft">{c.assumptions}</p><p className="text-sm text-soft">{c.missing}</p>
  {plan.tasks.map(report=>{const task=data.commitments.find(t=>t.id===report.commitmentId)!,link=data.milestones.find(l=>l.commitmentId===task.id),course=data.courses.find(item=>item.courseId===link?.courseId),blockers=data.dependencies.filter(d=>d.commitmentId===task.id),unallocated=Math.max(0,(report.remainingMinutes??0)-page.allocations.filter(a=>a.commitmentId===task.id).reduce((n,a)=>n+a.minutes,0));return <article key={task.id} className="space-y-2 border-t border-line pt-3 text-sm"><Link to={'/commitments/'+task.id} className="font-semibold underline">{task.title}</Link><p className="text-xs text-soft">{course&&`${c.course}: ${course.name} · `}{c.deadline}: {task.deadline??c.noDeadline} · {c.before}: {task.nextActionDate??c.noPlan} → {c.after}: {page.allocations.filter(a=>a.commitmentId===task.id).map(a=>a.date).sort()[0]??c.noPlan}</p>
   {!!blockers.length&&<p className="text-xs">{c.blocked}: {dependencyChains(task.id,data).join(' · ')}</p>}
   {task.planB&&<details className="text-xs text-soft"><summary>{zh?'已有的备用计划':'Existing fallback plan'}</summary><p className="whitespace-pre-wrap break-words">{task.planB}</p></details>}
   {report.issues.length>0&&<p className="text-xs text-danger">{report.issues.map(issue=>zh?({missing_estimate:'缺少估算',missing_deadline:'缺少截止日期',estimate_exhausted:'估算已用尽',overdue:'已逾期',blocked:'受阻',insufficient_capacity:'容量不足',start_earlier:'需更早开始',outside_semester:'超出预览范围'}[issue]):issue.replaceAll('_',' ')).join(' · ')}{report.unallocatedMinutes>0?` · ${report.unallocatedMinutes}m`:''}</p>}
   {(unallocated>0||report.issues.includes('overdue'))&&<p className="text-xs text-danger">{c.unfit}: {unallocated}m · {c.extension}</p>}
  </article>})}
 </section>
 </>
}
