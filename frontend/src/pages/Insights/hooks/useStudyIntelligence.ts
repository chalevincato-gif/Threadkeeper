import { useCallback,useEffect,useRef,useState } from 'react'
import { GetStudyIntelligenceAPI } from '@/apis/insights/GetStudyIntelligenceAPI'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
type State={kind:'loading'}|{kind:'error';message:string}|{kind:'ready';data:StudyIntelligenceResponse}
export function useStudyIntelligence(){
 const [state,setState]=useState<State>({kind:'loading'})
 const [historyDays,setHistoryDays]=useState(28),[zone,setZone]=useState(()=>loadPlanningPreferences().zone),[budget,setBudget]=useState(120)
 const [selectedDate,setSelectedDate]=useState<string|null>(null)
 const generation=useRef(0)
 const refresh=useCallback(()=>{
  const ticket=++generation.current,p=loadPlanningPreferences()
  return Promise.resolve().then(()=>{if(ticket===generation.current)setState({kind:'loading'});return new GetStudyIntelligenceAPI(zone,historyDays,p.start,p.end,budget).send()}).then(data=>{if(ticket===generation.current)setState({kind:'ready',data})},(error:unknown)=>{if(ticket===generation.current)setState({kind:'error',message:error instanceof Error?error.message:''})})
 },[zone,historyDays,budget])
 useEffect(()=>{void refresh();const update=()=>void refresh();const events=['focus','threadkeeper-focus','threadkeeper-tasks','threadkeeper-schedule','threadkeeper-academics'];events.forEach(event=>window.addEventListener(event,update));return()=>{generation.current+=1;events.forEach(event=>window.removeEventListener(event,update))}},[refresh])
 return {state,historyDays,setHistoryDays,zone,setZone,budget,setBudget,selectedDate,setSelectedDate,refresh}
}
