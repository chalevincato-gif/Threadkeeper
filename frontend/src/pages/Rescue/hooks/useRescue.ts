import { useEffect,useRef,useState } from 'react'
import { SimulateRescueAPI } from '@/apis/academics/SimulateRescueAPI'
import { PrepareRescuePlanAPI } from '@/apis/academics/PrepareRescuePlanAPI'
import { ApplyRescuePlanAPI } from '@/apis/academics/ApplyRescuePlanAPI'
import type { RescueScenario,RescuePreview,RecoveryStrategy,RescueApplication } from '@/objects/academics/RescuePreview'
import type { AcademicAllocation } from '@/objects/academics/SemesterJourneyResponse'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
import { localParts } from '@/pages/Schedule/functions/time'
import { APIError } from '@/system/api/apiRequest'
import {getWorkspace} from '@/system/api/workspace'
type Stage='editing'|'preview'|'confirm'|'uncertain'|'applied'
const storageKey=()=>'threadkeeper.rescue.pending.'+getWorkspace()
function restore():RescueApplication|null {
 try {
  const value=JSON.parse(sessionStorage.getItem(storageKey())??'null') as RescueApplication|null
  return value&&typeof value.requestId==='string'&&typeof value.scenario?.firstDate==='string'&&Array.isArray(value.scenario.studyDays)&&Array.isArray(value.scenario.dayChanges)&&Array.isArray(value.scenario.taskChanges)&&Array.isArray(value.blocks)&&value.blocks.length>0?value:null
 }catch{return null}
}
function initial():RescueScenario {const p=loadPlanningPreferences();return {firstDate:localParts(new Date().toISOString(),p.zone).slice(0,10),days:14,zoneId:p.zone,workingStart:p.start,workingEnd:p.end,dailyStudyMinutes:120,studyDays:[1,2,3,4,5],dayChanges:[],taskChanges:[]}}
export function useRescue() {
 const [restored]=useState(restore)
 const [pending,setPending]=useState<RescueApplication|null>(restored)
 const [scenario,setScenario]=useState<RescueScenario>(()=>pending?.scenario??initial())
 const [data,setData]=useState<RescuePreview|null>(null)
 const [stage,setStage]=useState<Stage>(pending?'uncertain':'editing')
 const [strategy,setStrategy]=useState<RecoveryStrategy>('deadline_first')
 const [allocations,setAllocations]=useState<AcademicAllocation[]>([])
 const [busy,setBusy]=useState(false),[error,setError]=useState('')
 const lock=useRef(false),mounted=useRef(true),generation=useRef(0)
 const run=<T,>(action:()=>Promise<T>,success:(value:T)=>void)=>{
  if(lock.current)return
  lock.current=true;setBusy(true);setError('')
  void Promise.resolve().then(action).then(value=>{if(mounted.current)success(value)}).catch((e:unknown)=>{if(mounted.current)setError(e instanceof Error?e.message:'Request failed')}).finally(()=>{lock.current=false;if(mounted.current)setBusy(false)})
 }
 const simulate=()=>{generation.current+=1;run(()=>new SimulateRescueAPI(scenario).send(),value=>{setData(value);setStrategy('deadline_first');setAllocations(value.strategies[0].forecast.allocations);setStage('preview')})}
 useEffect(()=>{mounted.current=true;return()=>{mounted.current=false}},[])
 useEffect(()=>{if(!restored){const ticket=generation.current;void new SimulateRescueAPI(initial()).send().then(value=>{if(mounted.current&&ticket===generation.current)setData(value)},(error:unknown)=>{if(mounted.current&&ticket===generation.current)setError(error instanceof Error?error.message:'Could not load rescue scenario / 无法加载补救情景')})}},[restored])
 const change=(value:RescueScenario)=>{setScenario(value);setStage('editing');setError('')}
 const switchStrategy=(value:RecoveryStrategy)=>{if(!data)return;setStrategy(value);setAllocations(data.strategies.find(p=>p.strategy===value)!.forecast.allocations)}
 const prepare=()=>{if(!data)return;const input={scenario,snapshot:data.snapshot,strategy,allocations,generatedAt:data.generatedAt};run(()=>new PrepareRescuePlanAPI(input).send(),blocks=>{setPending({...input,blocks,requestId:crypto.randomUUID()});setStage('confirm')})}
 const apply=()=>{if(!pending)return;run(async()=>{
  // Persist before sending so a reload can retry the same event identities.
  try{sessionStorage.setItem(storageKey(),JSON.stringify(pending))}catch{/* The mounted page retains the same request if session storage is unavailable. */}
  return new ApplyRescuePlanAPI(pending).send().catch((e:unknown)=>{
   const uncertain=!(e instanceof APIError)||e.status>=500||['NETWORK_ERROR','TIMEOUT','MALFORMED_RESPONSE'].includes(e.code)
   if(uncertain)setStage('uncertain');else {setStage('preview');setPending(null);try{sessionStorage.removeItem(storageKey())}catch{/* Optional recovery storage. */}}
   throw e
  })
 },()=>{setStage('applied');setPending(null);try{sessionStorage.removeItem(storageKey())}catch{/* Optional recovery storage. */}})}
 return {scenario,change,data,stage,strategy,allocations,setAllocations,busy,error,simulate,switchStrategy,prepare,pending,apply,
  back:()=>{setPending(null);setStage('preview')},restart:()=>{setStage('editing');setData(null);setAllocations([])}}
}
export type RescuePage=ReturnType<typeof useRescue>
