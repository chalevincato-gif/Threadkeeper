import { useCallback, useEffect, useRef, useState } from 'react'
import { GetRecommendationAPI } from '@/apis/planning/GetRecommendationAPI'
import { StartFocusSessionAPI } from '@/apis/focus/StartFocusSessionAPI'
import { GetActiveFocusSessionAPI } from '@/apis/focus/GetActiveFocusSessionAPI'
import { PauseFocusSessionAPI } from '@/apis/focus/PauseFocusSessionAPI'
import { ResumeFocusSessionAPI } from '@/apis/focus/ResumeFocusSessionAPI'
import { CompleteFocusSessionAPI } from '@/apis/focus/CompleteFocusSessionAPI'
import type { FocusSession } from '@/objects/focus/FocusSession'
import type { PlanningResponse } from '@/objects/planning/PlanningResponse'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export function useRecommendation() {
 const [data,setData] = useState<PlanningResponse | null>(null)
 const [error,setError] = useState('')
 const [busy,setBusy] = useState(true)
 const locked=useRef(false)
 const refreshVersion=useRef(0)
 const [now,setNow] = useState(() => Date.now())
 const [sessions,setSessions] = useState<FocusSession[]>([])
 const refresh = useCallback(() => {
  const version=++refreshVersion.current
  setBusy(true)
  return Promise.all([new GetRecommendationAPI().send(),new GetActiveFocusSessionAPI().send()])
   .then(([result,active]) => { if(version===refreshVersion.current) {setData(result); setSessions(active); setError(''); setNow(Date.now())} })
   .catch((e: unknown) => {if(version===refreshVersion.current)setError(e instanceof Error ? e.message : String(e))})
   .finally(() => {if(version===refreshVersion.current)setBusy(false)})
 },[])
 useEffect(() => { void Promise.resolve().then(refresh);const update=()=>{if(!document.hidden)void refresh()}; const timer = window.setInterval(update,15000);const events=['focus','storage','threadkeeper-preferences','threadkeeper-tasks','threadkeeper-schedule'];events.forEach(event=>window.addEventListener(event,update)); return () => {refreshVersion.current+=1;window.clearInterval(timer);events.forEach(event=>window.removeEventListener(event,update))} },[refresh])
 const start = (id: CommitmentId) => {
  if (locked.current) return
  locked.current=true
  setBusy(true)
  void new StartFocusSessionAPI(id).send().then(()=>refresh())
   .catch((e: unknown) => { setError(e instanceof Error ? e.message : String(e)); setBusy(false) }).finally(()=>{locked.current=false})
 }
 const transition = (id: string, action: 'pause' | 'resume' | 'complete') => {
  if(locked.current) return
  locked.current=true
  setBusy(true)
  const request = action === 'pause' ? new PauseFocusSessionAPI(id) : action === 'resume' ? new ResumeFocusSessionAPI(id) : new CompleteFocusSessionAPI(id)
  void request.send().then(()=>refresh()).catch((e: unknown) => { setError(e instanceof Error ? e.message : String(e)); setBusy(false) }).finally(()=>{locked.current=false})
 }
 return {data,error,busy,refresh,start,now,sessions,transition}
}
