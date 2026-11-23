import { useState } from 'react'
import { Link } from 'react-router-dom'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
import { useI18n } from '@/system/i18n/useI18n'
import { addDays } from '../functions/semester'
export function AcademicCalendar({semester,today,tasks}:{semester:SemesterRecord;today:string;tasks:CommitmentRecord[]}) {
 const {t,language}=useI18n()
 const [month,setMonth]=useState((today>=semester.startDate&&today<=semester.endDate?today:semester.startDate).slice(0,7))
 const [selected,setSelected]=useState<string|null>(null)
 const first=month+'-01'
 const weekday=(new Date(first+'T00:00:00Z').getUTCDay()+6)%7
 const dates=Array.from({length:42},(_,i)=>addDays(first,i-weekday))
 const onDay=tasks.filter(task=>task.deadline===selected)
 const locale=language==='zh'?'zh-CN':'en-GB'
 return <section aria-labelledby="academic-calendar-heading" className="rounded-2xl bg-surface p-4 sm:p-6">
  <div className="mb-4 flex flex-wrap items-center justify-between gap-3"><h2 id="academic-calendar-heading" className="text-xl font-semibold">{t('academic.calendar')}</h2>
   <label className="text-sm"><span className="sr-only">{t('academic.calendar')}</span><input type="month" value={month} min={semester.startDate.slice(0,7)} max={semester.endDate.slice(0,7)} onChange={event=>{if(/^\d{4}-\d{2}$/.test(event.target.value))setMonth(event.target.value)}} className="rounded-lg border border-line p-2"/></label></div>
  <div className="grid grid-cols-7 gap-1 text-center">{Array.from({length:7},(_,i)=><span key={i} className="py-2 text-xs text-soft">{new Intl.DateTimeFormat(locale,{weekday:'short',timeZone:'UTC'}).format(new Date('2026-11-'+String(2+i).padStart(2,'0')+'T00:00:00Z'))}</span>)}
   {dates.map(date=>{const due=tasks.filter(task=>task.deadline===date);return <button type="button" key={date} data-academic-date={date} aria-pressed={selected===date} aria-label={date+' · '+t('academic.deadlineCount',{count:due.length})}
    onClick={()=>setSelected(date)} className={`min-h-16 min-w-0 overflow-hidden rounded-lg border p-1 text-left text-xs ${selected===date?'border-clay bg-clay-soft':due.length?'border-honey/50 bg-honey-soft':'border-line/40'} ${date.slice(0,7)!==month?'opacity-40':''}`}>
     <span>{date.slice(-2)}</span>{due.length>0&&<span className="mt-1 block truncate font-medium">{due.length} · {due[0].title}</span>}
    </button>})}
  </div>
  {selected&&<div className="mt-4 space-y-2 text-sm"><h3 className="font-medium">{selected}</h3>{onDay.length?onDay.map(task=><Link key={task.id} to={`/commitments/${task.id}`} className="block break-words text-clay underline">{task.title}</Link>):<p className="text-soft">{t('academic.noDeadlines')}</p>}</div>}
 </section>
}
