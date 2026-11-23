import { useEffect, useState } from 'react'
import { GetFocusReviewAPI } from '@/apis/insights/GetFocusReviewAPI'
import type { FocusReviewResponse } from '@/objects/insights/apiTypes/FocusReviewResponse'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'
export function useFocusReview(weekStart: string) {
 const preferences=usePlanningPreferences()
 const key=JSON.stringify([weekStart,preferences])
 const [revision,setRevision]=useState(0)
 useEffect(()=>{const update=()=>setRevision(n=>n+1);const events=['focus','threadkeeper-focus','threadkeeper-tasks','threadkeeper-schedule'];events.forEach(e=>window.addEventListener(e,update));return()=>events.forEach(e=>window.removeEventListener(e,update))},[])
 const [result,setResult] = useState<{key:string;data:FocusReviewResponse|null;error:string}>({key:'',data:null,error:''})
 useEffect(() => {
  let active = true
  void new GetFocusReviewAPI(weekStart,preferences.zone).send()
   .then(data => { if(active) setResult({key,data,error:''}) })
   .catch((e: unknown) => { if(active) setResult({key,data:null,error:e instanceof Error ? e.message : String(e)}) })
  return () => { active = false }
 },[weekStart,key,preferences.zone,revision])
 return {...(result.key===key ? result : {data:null,error:''}),retry:()=>setRevision(n=>n+1)}
}
