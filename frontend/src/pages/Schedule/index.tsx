import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Modal } from '@/components/ui/Modal'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { useI18n } from '@/system/i18n/useI18n'
import type { ScheduleEvent, ScheduleOccurrence } from '@/objects/schedule/ScheduleEvent'
import { useSchedule } from './hooks/useSchedule'
import { EventForm } from './components/EventForm'
import { CalendarGrid } from './components/CalendarGrid'
import { EventDetails } from './components/EventDetails'
import { moveDate } from './functions/calendar'
import { localParts } from './functions/time'

export default function Schedule() {
  const page=useSchedule(), {t,language}=useI18n(), zh=language==='zh'
  const [selected,setSelected]=useState<{event:ScheduleEvent;occurrence:ScheduleOccurrence}|null>(null)
  const current=selected && page.state.status==='ready' ? page.state.list.occurrences.find(o=>o.eventId===selected.event.id && (selected.occurrence.originalDate ? o.originalDate===selected.occurrence.originalDate : o.interval.start===selected.occurrence.interval.start)) : null
  const heading=new Intl.DateTimeFormat(zh?'zh-CN':'en-GB',{month:'long',year:'numeric',timeZone:'UTC'}).format(new Date(`${page.date}T12:00:00Z`))
  const kindDots = { class: 'bg-info', work: 'bg-clay', appointment: 'bg-honey', personal: 'bg-sage' } as const
  const hasEvents = page.state.status === 'ready' && page.state.list.occurrences.length > 0
  return <div className="space-y-5">
    <header className="flex flex-wrap items-end justify-between gap-3 border-b border-line/70 pb-5">
      <div>
        <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{zh?"时间与节奏":"Time and rhythm"}</p>
        <h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('nav.schedule')}</h1>
        <p className="cozy-hand mt-1.5 text-sm text-soft">{zh?"为重要的事留出时间，也留一点空白。":"Make room for what matters. Leave a little space too."}</p>
      </div>
      <Button variant="primary" onClick={()=>page.create(page.date)}>{zh?"+ 添加活动":"+ Add activity"}</Button>
    </header>
    <div className="flex flex-wrap items-center justify-between gap-3">
      <div className="flex flex-wrap items-center gap-2"><Button aria-label={zh?"上一段时间":"Previous period"} onClick={()=>page.navigate(moveDate(page.date,page.view,-1))}>‹</Button><Button aria-label={zh?"下一段时间":"Next period"} onClick={()=>page.navigate(moveDate(page.date,page.view,1))}>›</Button><Button onClick={()=>page.navigate(localParts(new Date().toISOString(),page.zone).slice(0,10))}>{t('schedule.today')}</Button><h2 className="ml-2 text-lg font-semibold">{heading}</h2></div>
      <div className="flex items-center gap-2"><label className="sr-only" htmlFor="calendar-date">{zh?"选择日期":"Selected date"}</label><input id="calendar-date" type="date" value={page.date} onChange={e=>{if(e.target.value)page.navigate(e.target.value)}} className="max-w-40 rounded-lg border border-line px-2 py-1.5 text-sm"/>
        <div className="flex rounded-lg bg-muted p-1">{(['day','week','month'] as const).map((view,i)=><button key={view} aria-pressed={page.view===view} onClick={()=>page.setView(view)} className={`rounded-md px-3 py-1.5 text-sm ${page.view===view?'bg-surface font-semibold shadow-sm':'text-soft'}`}>{(zh?['日','周','月']:['Day','Week','Month'])[i]}</button>)}</div>
      </div>
    </div>
    <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-soft"><div className="flex flex-wrap gap-4">{(['class','work','appointment','personal'] as const).map(kind=><span key={kind} className="flex items-center gap-1.5"><span className={`h-2.5 w-2.5 rounded-full ${kindDots[kind]}`}/>{t(`schedule.${kind}`)}</span>)}</div><Link to="/settings?tab=preferences" className="hover:text-clay">{page.zone} · {zh?"设置":"Settings"}</Link></div>
    {page.state.status==='ready' && !hasEvents && <div className="flex items-center gap-4 rounded-2xl border border-dashed border-line bg-surface px-5 py-6">
      <Mascot mood="calm" className="h-14 w-14 shrink-0" />
      <div>
        <p className="font-display text-lg">{zh?"这段时间还空着。":"This stretch is open."}</p>
        <p className="mt-1 text-sm text-soft">{zh?"点击任意空白时段添加活动，或让这段时间保持空闲。":"Click any empty time to add something, or leave it open."}</p>
      </div>
    </div>}
    {page.state.status==='loading' && <p role="status" className="py-12 text-center text-soft">{t('schedule.loading')}</p>}
    {page.state.status==='error' && <div role="alert" className="rounded-xl bg-danger-soft p-5">{zh?"无法加载日历，请重试。":"Could not load your calendar."} <Button onClick={page.reload}>{t('schedule.retry')}</Button></div>}
    <CalendarGrid page={page} onSelect={(event,occurrence)=>setSelected({event,occurrence})}/>
    <div className="flex flex-wrap items-center justify-between gap-3 text-xs text-soft"><p>{zh?"点击空白时段添加活动；点击活动查看详情。":"Click an empty time to add an activity. Select a block for details."}</p><label className="flex items-center gap-2"><input type="checkbox" checked={page.showAvailability} onChange={e=>page.setShowAvailability(e.target.checked)}/>{zh?"显示空闲时间":"Show free time"}</label></div>
    {page.showAvailability && page.state.status==='ready' && <div className="flex flex-wrap gap-3 text-xs text-soft">{page.state.days.map((day,i)=><span key={page.dates[i]}>{page.dates[i]} · {Math.floor(day.availableMinutes/60)}h {day.availableMinutes%60}m {zh?"空闲":"free"}</span>)}</div>}
    {page.formOpen && <Modal title={t(page.selected?'schedule.edit':'schedule.create')} onClose={()=>{if(!page.pending)page.reset()}}><EventForm page={page}/></Modal>}
    {selected && !page.formOpen && <EventDetails page={page} event={selected.event} occurrence={current??selected.occurrence} close={()=>setSelected(null)}/>}
  </div>
}
