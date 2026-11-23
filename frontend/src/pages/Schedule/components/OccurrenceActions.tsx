import { useState } from 'react'
import type { ScheduleOccurrence, ScheduleEvent } from '@/objects/schedule/ScheduleEvent'
import type { useSchedule } from '../hooks/useSchedule'
import { localParts, localInstant } from '../functions/time'
import { useI18n } from '@/system/i18n/useI18n'
export function OccurrenceActions({occurrence:o,event,page}:{occurrence:ScheduleOccurrence;event:ScheduleEvent;page:ReturnType<typeof useSchedule>}) {
 const {language}=useI18n(), zh=language==='zh'
 const [open,setOpen]=useState(false)
 const [start,setStart]=useState(()=>localParts(o.interval.start,event.zoneId))
 const [end,setEnd]=useState(()=>localParts(o.interval.end,event.zoneId))
 const [error,setError]=useState('')
 if(!('Weekly' in event.recurrence) || !o.originalDate) return null
 const save=()=>{
  Promise.resolve().then(()=>{
   const replacement={start:localInstant(start,event.zoneId),end:localInstant(end,event.zoneId)}
   if(Date.parse(replacement.end)<=Date.parse(replacement.start)) throw new Error(zh?'结束时间必须晚于开始时间':'End must follow start')
   return page.changeOccurrence(o,replacement)
  }).then(saved=>{if(saved)setOpen(false)},e=>setError(String(e.message)))
 }
 return <div className="mt-2 space-y-2 text-sm">
  {o.exception && <p role="status">{o.exception==='cancelled'?(zh?'本次已取消':'Occurrence cancelled'):(zh?'本次已改期':'Occurrence rescheduled')} · {zh?'原日期':'Original date'}: {o.originalDate}</p>}
  <div className="flex flex-wrap gap-3">
   {o.exception!=='cancelled' && <button disabled={page.pending} onClick={()=>void page.changeOccurrence(o,null)}>{zh?'取消本次':'Cancel occurrence'}</button>}
   <button disabled={page.pending} onClick={()=>setOpen(v=>!v)}>{zh?'改期本次':'Reschedule occurrence'}</button>
   {o.exception && <button disabled={page.pending} onClick={()=>void page.changeOccurrence(o,'restore')}>{zh?'恢复本次':'Restore occurrence'}</button>}
  </div>
  {open && <div className="space-y-2">
   <p>{event.zoneId}</p>
   <label className="block">{zh?'开始':'Start'}<input type="datetime-local" step="1" value={start} onChange={e=>setStart(e.target.value)} className="block rounded border border-line bg-surface p-2"/></label>
   <label className="block">{zh?'结束':'End'}<input type="datetime-local" step="1" value={end} onChange={e=>setEnd(e.target.value)} className="block rounded border border-line bg-surface p-2"/></label>
   <p>{zh?'仅修改本次，保留每周规则。':'Only this occurrence changes; the weekly rule is preserved.'}</p>
   <button disabled={page.pending} onClick={save}>{zh?'保存本次':'Save occurrence'}</button>
   {error && <p role="alert">{error}</p>}
  </div>}
 </div>
}
