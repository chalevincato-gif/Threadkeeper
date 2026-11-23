import { useCallback, useEffect, useState } from 'react'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import { ListScheduleEventsAPI } from '@/apis/schedule/ListScheduleEventsAPI'
import { GetScheduleAvailabilityAPI } from '@/apis/schedule/GetScheduleAvailabilityAPI'
import { GetFocusReviewAPI } from '@/apis/insights/GetFocusReviewAPI'
import type { FocusReviewResponse } from '@/objects/insights/apiTypes/FocusReviewResponse'
import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'
import type { ScheduleAvailabilityResponse, ScheduleListResponse } from '@/objects/schedule/ScheduleEvent'
import { datePlus, localInstant, localParts } from '@/pages/Schedule/functions/time'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'

type Data = { tasks: CommitmentWithRisk[]; schedule: ScheduleListResponse; availability: ScheduleAvailabilityResponse; focusMinutes: number; focusReview: FocusReviewResponse }
type State = { status: 'loading' } | { status: 'error' } | { status: 'ready'; data: Data }
export function useDailyPlan() {
  const preferences = usePlanningPreferences()
  const [state,setState] = useState<State>({status:'loading'})
  const [revision,setRevision] = useState(0)
  const [now,setNow] = useState(() => new Date().toISOString())
  const today=localParts(now,preferences.zone).slice(0,10)
  const reload=useCallback(()=>setRevision(n=>n+1),[])
  useEffect(()=>{
    const update=()=>{setNow(new Date().toISOString());reload()}
    const timer=window.setInterval(update,60000)
    window.addEventListener('threadkeeper-tasks',update)
    window.addEventListener('threadkeeper-focus',update)
    window.addEventListener('threadkeeper-schedule',update)
    window.addEventListener('focus',update)
    return ()=>{window.clearInterval(timer);window.removeEventListener('threadkeeper-tasks',update);window.removeEventListener('threadkeeper-focus',update);window.removeEventListener('threadkeeper-schedule',update);window.removeEventListener('focus',update)}
  },[reload])
  useEffect(()=>{
    let active=true
    const instant=new Date().toISOString()
    void Promise.resolve().then(()=>Promise.all([
      new ListCommitmentsAPI('').send(),
      new ListScheduleEventsAPI({start:localInstant(`${today}T00:00`,preferences.zone),end:localInstant(`${datePlus(today,1)}T00:00`,preferences.zone)}).send(),
      new GetScheduleAvailabilityAPI({start:localInstant(`${today}T${preferences.start}`,preferences.zone),end:localInstant(`${today}T${preferences.end}`,preferences.zone)},preferences.zone,instant).send(),
      new GetFocusReviewAPI(datePlus(today,-6),preferences.zone).send(),
    ])).then(([tasks,schedule,availability,review])=>{if(active)setState({status:'ready',data:{tasks:tasks.commitments,schedule,availability,focusMinutes:review.days.find(d=>d.date===today)?.focusMinutes??0,focusReview:review}})},()=>{if(active)setState({status:'error'})})
    return ()=>{active=false}
  },[today,preferences.zone,preferences.start,preferences.end,revision])
  return {state,today,now,zone:preferences.zone,reload}
}
