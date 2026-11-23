import { useCallback, useEffect, useState, useRef, useMemo } from 'react'
import { SetScheduleExceptionAPI } from '@/apis/schedule/SetScheduleExceptionAPI'
import { DeleteScheduleExceptionAPI } from '@/apis/schedule/DeleteScheduleExceptionAPI'
import type { ScheduleOccurrence, TimeInterval } from '@/objects/schedule/ScheduleEvent'
import { ListScheduleEventsAPI } from '@/apis/schedule/ListScheduleEventsAPI'
import { GetScheduleAvailabilityAPI } from '@/apis/schedule/GetScheduleAvailabilityAPI'
import { CreateScheduleEventAPI } from '@/apis/schedule/CreateScheduleEventAPI'
import { UpdateScheduleEventAPI } from '@/apis/schedule/UpdateScheduleEventAPI'
import { DeleteScheduleEventAPI } from '@/apis/schedule/DeleteScheduleEventAPI'
import type { Recurrence, ScheduleEvent, ScheduleListResponse, ScheduleAvailabilityResponse } from '@/objects/schedule/ScheduleEvent'
import { datePlus, localInstant, localParts } from '../functions/time'
import { blank, editing } from '../objects/FormData'
import type { EventFormData } from '../objects/FormData'
import { loadWorkingWindow } from '@/system/time/WorkingWindow'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'
import { calendarDates, mergeCalendar, queryWindows } from '../functions/calendar'
import type { CalendarView } from '../functions/calendar'

type State = { status: 'loading' } | { status: 'error'; message: string } | { status: 'ready'; list: ScheduleListResponse; days: ScheduleAvailabilityResponse[] }
export function useSchedule() {
  const preferences=usePlanningPreferences(), zone=preferences.zone
  const [date,setDate] = useState(() => localParts(new Date().toISOString(),loadWorkingWindow().zone).slice(0,10))
  const [view,setView] = useState<CalendarView>('week')
  const [showAvailability,setShowAvailability] = useState(false)
  const [formOpen,setFormOpen] = useState(false)
  const dates=calendarDates(date,view)
  const week=dates[0]
  const hours=useMemo(()=>({start:preferences.start,end:preferences.end}),[preferences.start,preferences.end])
  const [state,setState] = useState<State>({status:'loading'})
  const [revision,setRevision] = useState(0)
  const [form,setForm] = useState<EventFormData>(() => blank(week,zone))
  const [selected,setSelected] = useState<ScheduleEvent | null>(null)
  const actionPending=useRef(false)
  const [pending,setPending] = useState(false)
  const [error,setError] = useState('')
  useEffect(() => {
    let active = true
    Promise.resolve().then(async () => {
      const range=calendarDates(date,view)
      const list=await Promise.all(queryWindows(range,zone).map(window => new ListScheduleEventsAPI(window).send())).then(mergeCalendar)
      const now = new Date().toISOString()
      const days=showAvailability ? await Promise.all(range.map(day => new GetScheduleAvailabilityAPI({start:localInstant(`${day}T${hours.start}`,zone),end:localInstant(`${day}T${hours.end}`,zone)},zone,now).send())) : []
      return [list,days] as const
    }).then(([list,days]) => { if(active) setState({status:'ready',list,days}) },e => { if(active) setState({status:'error',message:String(e.message)}) })
    return () => { active=false }
  },[date,view,zone,hours,revision,showAvailability])
  useEffect(() => {
    const refresh=()=>setRevision(n=>n+1)
    const timer=window.setInterval(refresh,60000)
    window.addEventListener('focus',refresh)
    window.addEventListener('threadkeeper-schedule',refresh)
    return ()=>{window.clearInterval(timer);window.removeEventListener('focus',refresh);window.removeEventListener('threadkeeper-schedule',refresh)}
  },[])
  const reload=useCallback(() => {setState({status:'loading'});setRevision(n=>n+1)},[])
  function navigate(value: string) {setState({status:'loading'});setDate(value)}
  function create(value: string, time='09:00') {setSelected(null);setForm({...blank(value,zone),start:time,end:time==='23:30'?'00:00':`${String(Math.floor((Number(time.slice(0,2))*60+Number(time.slice(3))+30)/60)).padStart(2,'0')}:${String((Number(time.slice(3))+30)%60).padStart(2,'0')}`,overnight:time==='23:30',weekday:((new Date(`${value}T12:00:00Z`).getUTCDay()+6)%7)+1});setError('');setFormOpen(true)}
  function edit(event: ScheduleEvent) {setSelected(event);setForm(editing(event));setError('');setFormOpen(true)}
  function reset() {setSelected(null);setForm(blank(date,zone));setError('');setFormOpen(false)}
  async function save() {
    if(actionPending.current) return
    actionPending.current=true
    setPending(true);setError('')
    await Promise.resolve().then(async () => {
      if(!form.title.trim()) throw new Error('SCHEDULE_INVALID')
      const recurrence: Recurrence = form.mode==='weekly' ? {Weekly:{weekday:form.weekday,start:form.start+':00',end:form.end+':00',endsNextDay:form.overnight,validFrom:form.validFrom,validUntil:form.validUntil||null}} : {Once:{start:localInstant(`${form.date}T${form.start}`,form.zoneId),end:localInstant(`${(form.overnight ? datePlus(form.date,1) : form.endDate)}T${form.end}`,form.zoneId)}}
      const args=[form.title,form.kind,form.zoneId,recurrence] as const
      return selected ? new UpdateScheduleEventAPI(selected.id,...args).send() : new CreateScheduleEventAPI(...args).send()
    }).then(()=>{reset()},e=>setError(String(e.message)))
    setPending(false)
    actionPending.current=false
  }
  async function remove(event: ScheduleEvent, confirmation: string) {
    if(actionPending.current) return false
    if(!window.confirm(confirmation)) return false
    actionPending.current=true
    setPending(true);setError('')
    const saved=await new DeleteScheduleEventAPI(event.id).send().then(()=>{reset();return true},e=>{setError(String(e.message));return false})
    setPending(false)
    actionPending.current=false
    return saved
  }
  async function changeOccurrence(o: ScheduleOccurrence, replacement: TimeInterval | null | 'restore') {
    if(actionPending.current || !o.originalDate) return false
    actionPending.current=true;setPending(true);setError('')
    const saved=await Promise.resolve().then(() => replacement==='restore'
      ? new DeleteScheduleExceptionAPI(o.eventId,o.originalDate!).send()
      : new SetScheduleExceptionAPI(o.eventId,o.originalDate!,replacement).send())
      .then(()=>true,e=>{setError(String(e.message));return false})
    actionPending.current=false;setPending(false)
    return saved
  }
  return {date,view,setView:(value:CalendarView)=>{setState({status:'loading'});setView(value)},dates,showAvailability,setShowAvailability,formOpen,create,changeOccurrence,zone,week,navigate,hours,state,reload,form,setForm,selected,pending,error,edit,reset,save,remove}
}
