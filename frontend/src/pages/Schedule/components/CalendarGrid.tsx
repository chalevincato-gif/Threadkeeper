import { useEffect, useRef, useState } from 'react'
import type { ScheduleEvent, ScheduleOccurrence } from '@/objects/schedule/ScheduleEvent'
import type { useSchedule } from '../hooks/useSchedule'
import { calendarBlocks, categoryClasses, dayBounds, dayOccurrences, occurrenceKey } from '../functions/calendar'
import { localParts } from '../functions/time'
import { useI18n } from '@/system/i18n/useI18n'

export function CalendarGrid({ page, onSelect }: { page: ReturnType<typeof useSchedule>; onSelect: (event: ScheduleEvent, occurrence: ScheduleOccurrence) => void }) {
  const { t, language } = useI18n()
  const zh = language === 'zh'
  const [now, setNow] = useState(() => Date.now())
  const scroll = useRef<HTMLDivElement>(null)
  const position = useRef({ range: '', top: 7 * 60 })
  const rangeKey = page.dates.join(',')
  useEffect(() => { const id = window.setInterval(() => setNow(Date.now()), 30000); return () => window.clearInterval(id) }, [])
  useEffect(() => {
    if (!scroll.current) return
    scroll.current.scrollTop = position.current.range === rangeKey ? position.current.top : 7 * 60
    position.current = { range: rangeKey, top: scroll.current.scrollTop }
  }, [rangeKey, page.view, page.state.status])
  if (page.state.status !== 'ready') return null
  const list = page.state.list
  const today = localParts(new Date(now).toISOString(), page.zone).slice(0, 10)
  const time = (instant: string) => new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { timeZone: page.zone, hour: '2-digit', minute: '2-digit' }).format(new Date(instant))
  const label = (date: string) => new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { weekday: 'short', day: 'numeric', timeZone: 'UTC' }).format(new Date(`${date}T12:00:00Z`))
  if (page.view === 'month') return <div className="overflow-x-auto rounded-2xl border border-line bg-surface" data-testid="month-calendar">
    <div className="grid min-w-[640px] grid-cols-7">{page.dates.slice(0, 7).map(date => <div key={date} className="border-b border-line p-3 text-center text-xs font-semibold text-soft">{label(date).split(' ')[0]}</div>)}
      {page.dates.map(date => <div key={date} className={`min-h-32 min-w-0 border-b border-r border-line/60 p-2 ${date.slice(0, 7) !== page.date.slice(0, 7) ? 'bg-muted/40' : ''}`}>
        <button aria-label={`${zh ? '添加活动' : 'Add activity'} ${date}`} onClick={() => page.create(date)} className={`mb-2 flex h-7 w-7 items-center justify-center rounded-full text-sm ${date === today ? 'bg-clay text-on-accent' : 'hover:bg-muted'}`}>{Number(date.slice(8))}</button>
        <div className="space-y-1">{dayOccurrences(list, date, page.zone).map(({ event, occurrence }) => <button key={occurrenceKey(occurrence)} onClick={() => onSelect(event, occurrence)}
          className={`block w-full truncate rounded px-1.5 py-1 text-left text-xs ${categoryClasses[event.kind]} ${occurrence.exception === 'cancelled' ? 'line-through opacity-60' : ''}`}>{time(occurrence.interval.start)} {event.title}</button>)}</div>
      </div>)}
    </div>
  </div>
  const maxMinutes = Math.max(...page.dates.map(date => { const b = dayBounds(date, page.zone); return (b.end - b.start) / 60000 }))
  return <div ref={scroll} onScroll={e=>{position.current={range:rangeKey,top:e.currentTarget.scrollTop}}} className="relative max-h-[70dvh] overflow-auto rounded-2xl border border-line bg-surface" data-testid="time-calendar">
    <div className={page.view === 'week' ? 'min-w-[850px]' : 'min-w-[280px]'}>
      <div className="sticky top-0 z-30 grid bg-surface shadow-sm" style={{ gridTemplateColumns: `52px repeat(${page.dates.length}, minmax(0,1fr))` }}>
        <div className="border-b border-line p-2 text-[10px] text-soft">{zh ? '时间' : 'Time'}</div>
        {page.dates.map(date => <button key={date} onClick={() => { page.navigate(date); page.setView('day') }} className={`border-b border-l border-line py-3 text-sm ${date === today ? 'bg-clay-soft font-semibold text-clay' : 'text-soft'}`}>
          {label(date)}{(dayBounds(date,page.zone).end-dayBounds(date,page.zone).start)!==86400000 && <span className="block text-[10px]">{zh ? '时钟调整日 · 见列内时间' : 'Clock change · local times below'}</span>}
        </button>)}
      </div>
      <div className="grid" style={{ gridTemplateColumns: `52px repeat(${page.dates.length}, minmax(0,1fr))` }}>
        <div className="relative bg-surface text-[10px] tabular-nums text-soft" style={{ height: maxMinutes }}>{Array.from({ length: Math.ceil(maxMinutes / 60) }, (_, hour) => <span key={hour} className="absolute right-2" style={{ top: hour * 60 + 2 }}>{page.view==='day'?time(new Date(dayBounds(page.dates[0],page.zone).start+hour*3600000).toISOString()):`${String(hour).padStart(2,'0')}:00`}</span>)}</div>
        {page.dates.map(date => {
          const bounds = dayBounds(date, page.zone)
          const minutes = (bounds.end - bounds.start) / 60000
          const shift = minutes !== 1440
          return <div key={date} className={`relative border-l border-line ${date === today ? 'bg-clay-soft/10' : ''}`} style={{ height: maxMinutes }} data-date={date}>
            {Array.from({ length: minutes / 30 }, (_, half) => {
              const instant = new Date(bounds.start + half * 1800000).toISOString()
              const local = localParts(instant, page.zone)
              return <button key={instant} aria-label={`${zh ? '添加活动' : 'Add activity'} ${date} ${local.slice(11,16)}`} onClick={() => page.create(date,local.slice(11,16))}
                className={`absolute w-full text-left hover:bg-clay-soft/40 ${half % 2 === 0 ? 'border-t border-line/70' : 'border-t border-dashed border-line/30'}`} style={{ top: half * 30, height: 30 }}>
                {shift && half % 2 === 0 && <span className="px-1 text-[9px] text-soft">{time(instant)} {new Intl.DateTimeFormat('en',{timeZone:page.zone,timeZoneName:'shortOffset'}).formatToParts(new Date(instant)).find(p=>p.type==='timeZoneName')?.value}</span>}
              </button>
            })}
            {calendarBlocks(list,date,page.zone).map(block => <button key={occurrenceKey(block.occurrence)} data-testid="calendar-event" onClick={() => onSelect(block.event,block.occurrence)}
              aria-label={`${block.event.title}, ${time(block.occurrence.interval.start)}–${time(block.occurrence.interval.end)}${block.occurrence.exception === 'cancelled' ? (zh?'，已取消':', cancelled') : ''}`}
              className={`absolute z-10 overflow-hidden rounded-md border-l-[3px] px-1.5 py-1 text-left text-xs leading-tight shadow-sm hover:brightness-95 ${categoryClasses[block.event.kind]} ${block.occurrence.exception==='cancelled' ? 'border border-dashed line-through opacity-65' : ''}`}
              style={{ top:block.top, height:Math.max(block.height,22), left:`calc(${block.lane / block.lanes * 100}% + 2px)`, width:`calc(${100 / block.lanes}% - 4px)` }}>
              <span className="block truncate font-semibold">{block.event.title}</span><span className="block truncate text-[10px]">{time(block.occurrence.interval.start)}–{time(block.occurrence.interval.end)}</span>
              {block.occurrence.exception && <span className="block text-[10px]">{block.occurrence.exception==='cancelled'?(zh?'已取消':'Cancelled'):(zh?'已改期':'Rescheduled')}</span>}
            </button>)}
            {date===today && now>=bounds.start && now<bounds.end && <div aria-label={zh?'当前时间':'Current time'} className="pointer-events-none absolute z-20 h-0.5 w-full bg-danger" style={{top:(now-bounds.start)/60000}}><span className="absolute -left-1 -top-1 h-2.5 w-2.5 rounded-full bg-danger"/></div>}
            {minutes<maxMinutes && <div className="absolute bottom-0 w-full bg-muted/60" style={{height:maxMinutes-minutes}}/>}
          </div>
        })}
      </div>
    </div>
    <span className="sr-only">{t('schedule.description')}</span>
  </div>
}
