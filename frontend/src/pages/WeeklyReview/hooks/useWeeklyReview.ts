import { useEffect, useState } from 'react'
import { GetWeeklyReviewAPI } from '@/apis/insights/GetWeeklyReviewAPI'
import type { WeeklyReviewResponse } from '@/objects/insights/apiTypes/WeeklyReviewResponse'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'
type ReviewState = {status:'loading'} | {status:'error';message:string} | {status:'ready';data:WeeklyReviewResponse}
export function useWeeklyReview(failureMessage: string) {
 const {zone}=usePlanningPreferences()
 const [revision,setRevision]=useState(0)
 useEffect(()=>{const update=()=>setRevision(n=>n+1);const events=['focus','threadkeeper-tasks'];events.forEach(e=>window.addEventListener(e,update));return()=>events.forEach(e=>window.removeEventListener(e,update))},[])
 const [result,setResult]=useState<{zone:string;state:ReviewState}>({zone:'',state:{status:'loading'}})
 useEffect(()=>{
  let active=true
  void new GetWeeklyReviewAPI().send().then(data=>{if(active)setResult({zone,state:{status:'ready',data}})},()=>{if(active)setResult({zone,state:{status:'error',message:failureMessage}})})
  return ()=>{active=false}
 },[failureMessage,zone,revision])
 const state:ReviewState=result.zone===zone ? result.state : {status:'loading'}
 return {...state,retry:()=>setRevision(n=>n+1)}
}
