import { useCallback, useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { GetSemesterJourneyAPI } from '@/apis/academics/GetSemesterJourneyAPI'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
import { toSemesterId } from '@/objects/academics/SemesterId'
import type { SemesterId } from '@/objects/academics/SemesterId'
import type { APIMessage } from '@/system/api/APIMessage'
import { APIError } from '@/system/api/apiRequest'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
import { useI18n } from '@/system/i18n/useI18n'
import { preferredSemester } from '../functions/semester'

type State = { kind:'loading' } | { kind:'error' } | { kind:'ready'; data:SemesterJourneyResponse; stale?:boolean }
export function useSemesterJourney(summaryOnly=false) {
  const {t}=useI18n()
  const [params,setParams]=useSearchParams()
  const selected=params.get('semester')
  const course=params.get('course')
  const [state,setState]=useState<State>({kind:'loading'})
  const [budget,setBudget]=useState(120)
  const [studyDays,setStudyDays]=useState<number[]>([1,2,3,4,5])
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  const [uncertain,setUncertain]=useState(false)
  const [checking,setChecking]=useState(false)
  const generation=useRef(0),locked=useRef(false),retryRequest=useRef<APIMessage<unknown>|null>(null)
  const refresh=useCallback(async()=>{
    const ticket=++generation.current
    const preferences=loadPlanningPreferences()
    const fetch=(id:SemesterId|null)=>new GetSemesterJourneyAPI(id,preferences.start,preferences.end,budget,studyDays).send()
    void Promise.resolve().then(()=>{if(ticket===generation.current)setChecking(true)})
    return Promise.resolve().then(()=>fetch(!summaryOnly&&selected?toSemesterId(selected):null)).then(async data=>{
      const first=preferredSemester(data.semesters,data.today)
      const result=!summaryOnly&&!selected&&first?await fetch(first.semesterId):data
      if(ticket===generation.current)setState({kind:'ready',data:result})
    }).catch(()=>{if(ticket===generation.current)setState(previous=>previous.kind==='ready'?{...previous,stale:true}:{kind:'error'})})
      .finally(()=>{if(ticket===generation.current)setChecking(false)})
  },[selected,budget,studyDays,summaryOnly])
  useEffect(()=>{
    void refresh()
    const update=()=>void refresh()
    window.addEventListener('focus',update);window.addEventListener('threadkeeper-preferences',update)
    return ()=>{generation.current+=1;window.removeEventListener('focus',update);window.removeEventListener('threadkeeper-preferences',update)}
  },[refresh])
  const save=(request:APIMessage<unknown>):Promise<boolean>=>{
    if(locked.current)return Promise.resolve(false)
    locked.current=true;retryRequest.current=request;setBusy(true);setError('')
    return request.send().then(()=>{retryRequest.current=null;setUncertain(false);void refresh();return true},(failure:unknown)=>{
      const lost=failure instanceof APIError&&['NETWORK_ERROR','TIMEOUT','MALFORMED_RESPONSE'].includes(failure.code)
      setUncertain(lost);setError(lost?t('academic.uncertain'):failure instanceof Error?failure.message:t('academic.error'))
      if(!lost)retryRequest.current=null
      void refresh();return false
    }).finally(()=>{locked.current=false;setBusy(false)})
  }
  const select=(id:SemesterId)=>setParams({semester:id})
  return {state,selected,course,select,selectCourse:(id:string|null)=>{
    const next=new URLSearchParams(params)
    if(id)next.set('course',id);else next.delete('course')
    setParams(next)
  },budget,setBudget,studyDays,setStudyDays,refresh,checking,busy,error,uncertain,save,
    retry:()=>{const request=retryRequest.current;return request?save(request).then(ok=>ok?request:null):Promise.resolve(null)}}
}
