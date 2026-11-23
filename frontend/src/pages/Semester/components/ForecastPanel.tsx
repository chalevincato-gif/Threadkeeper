import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { useI18n } from '@/system/i18n/useI18n'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
import { addDays } from '../functions/semester'
export function ForecastPanel({data,budget,onBudget,studyDays,onStudyDays}:{data:SemesterJourneyResponse;budget:number;onBudget:(n:number)=>void;studyDays:number[];onStudyDays:(n:number[])=>void}) {
 const {t,language}=useI18n()
 const [visible,setVisible]=useState(6)
 const [selected,setSelected]=useState<string|null>(null)
 const forecast=data.forecast
 const currentWeeks=forecast.weeks.filter(week=>addDays(week.startDate,6)>=data.today)
 const weeks=(currentWeeks.length?currentWeeks:forecast.weeks).slice(0,visible)
 const picked=selected??weeks[0]?.startDate
 const plan=forecast.allocations.filter(a=>picked&&a.date>=picked&&a.date<=addDays(picked,6))
 const warningTasks=forecast.tasks.filter(task=>task.issues.length)
 const locale=language==='zh'?'zh-CN':'en-GB'
 return <section className="space-y-5" aria-labelledby="academic-forecast-heading">
  <header><h2 id="academic-forecast-heading" className="text-xl font-semibold">{t('academic.forecast')}</h2><p className="mt-2 max-w-3xl text-sm leading-relaxed text-soft">{t('academic.forecastNote')}</p><p className="mt-2 text-xs text-soft">{t('academic.scope')}</p></header>
  <details className="rounded-xl bg-muted/50 p-4"><summary className="text-sm font-medium">{t('academic.capacity')} · {t('academic.dailyBudget',{minutes:budget})}</summary>
   <form className="mt-3 flex flex-wrap items-end gap-3" onSubmit={event=>{event.preventDefault();onBudget(Number(new FormData(event.currentTarget).get('budget')))}}><label className="text-sm">{t('academic.budget')}<input name="budget" type="number" min={15} max={720} required defaultValue={budget} className="mt-1 block w-36 rounded-lg border border-line p-2"/></label><Button type="submit">{t('academic.save')}</Button></form>
   <fieldset className="mt-4 flex flex-wrap gap-3"><legend className="mb-2 text-sm">{t('academic.studyDays')}</legend>{Array.from({length:7},(_,i)=>i+1).map(day=><label key={day} className="flex items-center gap-2 text-sm"><input type="checkbox" checked={studyDays.includes(day)} onChange={()=>onStudyDays(studyDays.includes(day)?studyDays.filter(d=>d!==day):[...studyDays,day].toSorted())}/>{new Intl.DateTimeFormat(locale,{weekday:'short',timeZone:'UTC'}).format(new Date('2026-11-'+String(day+1).padStart(2,'0')+'T00:00:00Z'))}</label>)}</fieldset>
   <p className="mt-3 text-xs leading-relaxed text-soft">{t('academic.working')}</p>
  </details>
  <p className="text-sm text-soft">{t('academic.uncertainty',{estimates:forecast.unknownEstimates,deadlines:forecast.unknownDeadlines})}</p>
  <p className="max-w-3xl text-xs leading-relaxed text-soft">{t('academic.method')}</p>
  <div className="space-y-3">{weeks.map(week=><div key={week.startDate} data-academic-week={week.startDate} className="rounded-xl bg-surface p-3 sm:p-4">
   <button type="button" aria-pressed={picked===week.startDate} onClick={()=>setSelected(week.startDate)} className="mb-3 flex w-full flex-wrap items-center justify-between gap-2 rounded-lg text-left text-sm">
    <span className="font-medium">{t('academic.week',{date:week.startDate})}{week.overloaded&&<span className="ml-2 text-danger"> · {t('academic.overloaded')}</span>}</span>
    <span className="text-xs text-soft">{t('academic.planned')} {t('academic.minutes',{minutes:week.allocatedMinutes})} / {t('academic.capacity')} {t('academic.minutes',{minutes:week.capacityMinutes})} · {t('academic.dueWork')} {t('academic.minutes',{minutes:week.dueMinutes})}</span>
   </button>
   <div className="grid grid-cols-7 gap-1 sm:gap-2">{Array.from({length:7},(_,i)=>{const date=addDays(week.startDate,i);const day=forecast.days.find(d=>d.date===date);const minutes=forecast.allocations.filter(a=>a.date===date).reduce((sum,a)=>sum+a.minutes,0)
    return <button key={date} type="button" onClick={()=>setSelected(week.startDate)} aria-label={date+' · '+t('academic.planned')+' '+minutes+' / '+(day?.capacityMinutes??0)+' min'} className={`min-h-12 min-w-0 rounded-lg p-1 text-center text-[10px] sm:text-xs ${!day||!day.capacityMinutes?'bg-muted/40 text-soft':minutes>=day.capacityMinutes?'bg-honey-soft text-honey':minutes?'bg-sage-soft text-sage':'bg-muted/50 text-soft'}`}><span className="block">{date.slice(5)}</span><span>{minutes}/{day?.capacityMinutes??0}</span></button>})}</div>
   {week.deadlineCount>=3&&<p className="mt-3 text-xs leading-relaxed text-honey">{t('academic.clusters')}</p>}
  </div>)}</div>
  {currentWeeks.length>visible&&<Button onClick={()=>setVisible(n=>n+6)}>{t('academic.moreWeeks')}</Button>}
  <details className="rounded-xl border border-line p-4" open={undefined}><summary className="text-sm font-medium">{t('academic.allocation')} · {picked}</summary>
   <div className="mt-3 divide-y divide-line text-sm">{plan.length?plan.map(item=><div key={item.date+item.commitmentId} className="flex flex-wrap justify-between gap-2 py-2"><Link to={`/commitments/${item.commitmentId}`} className="break-words text-clay underline">{data.commitments.find(task=>task.id===item.commitmentId)?.title}</Link><span className="text-soft">{item.date} · {t('academic.minutes',{minutes:item.minutes})}</span></div>):<p className="text-soft">{t('academic.noAllocation')}</p>}</div>
  </details>
  <section aria-label={t('academic.warnings')} className="space-y-3"><h3 className="font-medium">{t('academic.warnings')}</h3>
   {!warningTasks.length&&<p className="text-sm text-soft">{t('academic.noWarnings')}</p>}
   {warningTasks.slice(0,4).map(report=><article key={report.commitmentId} className="rounded-xl bg-honey-soft/60 p-4 text-sm"><Link className="font-medium text-clay underline" to={`/commitments/${report.commitmentId}`}>{data.commitments.find(task=>task.id===report.commitmentId)?.title}</Link>
    <ul className="mt-2 space-y-1 text-soft">{report.issues.map(issue=><li key={issue}>{t(`academic.${issue}`)}</li>)}</ul>
   </article>)}
   <details className="py-2 text-sm"><summary>{t('academic.allocation')} · {forecast.tasks.length}</summary><div className="mt-3 divide-y divide-line">{forecast.tasks.map(report=><div key={report.commitmentId} className="space-y-1 py-3"><Link to={`/commitments/${report.commitmentId}`} className="text-clay underline">{data.commitments.find(task=>task.id===report.commitmentId)?.title}</Link><p className="text-soft">{report.suggestedStart?t('academic.startOn',{date:report.suggestedStart}):t('academic.noAllocation')}</p>{report.latestStart&&<p className="text-soft">{t('academic.latest',{date:report.latestStart})}</p>}{report.issues.map(issue=><p key={issue} className="text-xs text-soft">{t(`academic.${issue}`)}</p>)}</div>)}</div></details>
  </section>
  <p className="text-xs leading-relaxed text-soft">{t('academic.past')}</p>
 </section>
}
