import type { RescuePage } from '../hooks/useRescue'
import { copy } from '../objects/copy'
import { Button } from '@/components/ui/Button'
export function ScenarioPanel({page,zh}:{page:RescuePage;zh:boolean}) {
 const c=copy[zh?'zh':'en'],s=page.scenario,disabled=page.busy||['confirm','uncertain'].includes(page.stage)
 const dates=Array.from({length:s.days},(_,i)=>new Date(Date.parse(s.firstDate+'T00:00:00Z')+i*86400000).toISOString().slice(0,10))
 const field='mt-1 block w-full rounded-lg border border-line bg-surface p-2 text-sm'
 return <section className="space-y-4 rounded-2xl border border-line bg-surface p-5">
  <h2 className="text-xl font-semibold">{c.scenario}</h2>
  <fieldset disabled={disabled} className="space-y-4 disabled:opacity-60"><div className="grid gap-3 sm:grid-cols-3">
   <label>{c.start}<input name="firstDate" type="date" required value={s.firstDate} onChange={e=>{if(e.target.value)page.change({...s,firstDate:e.target.value,dayChanges:[]})}} className={field}/></label>
   <label>{c.days}<input name="days" type="number" min={1} max={28} value={s.days} onChange={e=>page.change({...s,days:Math.max(1,Math.min(28,Number(e.target.value))),dayChanges:[]})} className={field}/></label>
   <label>{c.budget}<input name="budget" type="number" min={15} max={720} value={s.dailyStudyMinutes} onChange={e=>page.change({...s,dailyStudyMinutes:Number(e.target.value)})} className={field}/></label>
   <label>{c.workingStart}<input type="time" value={s.workingStart} onChange={e=>page.change({...s,workingStart:e.target.value})} className={field}/></label>
   <label>{c.workingEnd}<input type="time" value={s.workingEnd} onChange={e=>page.change({...s,workingEnd:e.target.value})} className={field}/></label>
   <label>{c.zone}<input value={s.zoneId} onChange={e=>page.change({...s,zoneId:e.target.value})} className={field}/></label>
  </div><div><p className="mb-2 text-sm">{c.weekdays}</p><div className="flex flex-wrap gap-3">{[1,2,3,4,5,6,7].map(day=><label key={day} className="flex items-center gap-1 text-sm"><input type="checkbox" checked={s.studyDays.includes(day)} onChange={e=>page.change({...s,studyDays:e.target.checked?[...s.studyDays,day]:s.studyDays.filter(d=>d!==day)})}/>{zh?['一','二','三','四','五','六','日'][day-1]:['Mon','Tue','Wed','Thu','Fri','Sat','Sun'][day-1]}</label>)}</div></div>
  <details><summary className="cursor-pointer font-semibold">{c.disruptions}</summary><div className="mt-3 max-h-80 space-y-3 overflow-auto">{dates.map(date=>{
   const change=s.dayChanges.find(d=>d.date===date)??{date,lost:false,reducedMinutes:0,unexpectedMinutes:0}
   const update=(value:typeof change)=>page.change({...s,dayChanges:[...s.dayChanges.filter(d=>d.date!==date),value]})
   return <div key={date} className="grid items-end gap-3 rounded-xl bg-muted/40 p-3 sm:grid-cols-3"><label className="flex items-center gap-2 text-sm"><input aria-label={c.lost+' '+date} type="checkbox" checked={change.lost} onChange={e=>update({...change,lost:e.target.checked})}/>{date} · {c.lost}</label><label className="text-xs">{c.reduced}<input aria-label={c.reduced+' '+date} type="number" min={0} max={720} value={change.reducedMinutes} onChange={e=>update({...change,reducedMinutes:Number(e.target.value)})} className={field}/></label><label className="text-xs">{c.unexpected}<input aria-label={c.unexpected+' '+date} type="number" min={0} max={1440} value={change.unexpectedMinutes} onChange={e=>update({...change,unexpectedMinutes:Number(e.target.value)})} className={field}/></label></div>
  })}</div></details>
  <details><summary className="cursor-pointer font-semibold">{c.tasks}</summary><div className="mt-3 max-h-80 space-y-3 overflow-auto">{page.data?.commitments.filter(t=>!['completed','cancelled'].includes(t.status)).map(task=>{
   const change=s.taskChanges.find(t=>t.commitmentId===task.id)??{commitmentId:task.id,availableFrom:null,extraMinutes:0}
   const update=(value:typeof change)=>page.change({...s,taskChanges:[...s.taskChanges.filter(t=>t.commitmentId!==task.id),value]})
   return <div key={task.id} className="grid items-end gap-3 rounded-xl bg-muted/40 p-3 sm:grid-cols-3"><span className="break-words text-sm">{task.title}</span><label className="text-xs">{c.from}<input aria-label={c.from+' '+task.title} type="date" value={change.availableFrom??''} onChange={e=>update({...change,availableFrom:e.target.value||null})} className={field}/></label><label className="text-xs">{c.extra}<input aria-label={c.extra+' '+task.title} type="number" min={0} max={10080} value={change.extraMinutes} onChange={e=>update({...change,extraMinutes:Number(e.target.value)})} className={field}/></label></div>
  })}</div></details>
  <Button variant="primary" onClick={page.simulate}>{page.busy?c.loading:c.simulate}</Button>
  </fieldset>{page.stage==='editing'&&page.data&&<p className="text-xs text-soft">{c.dirty}</p>}
 </section>
}
