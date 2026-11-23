import { useState } from 'react'
import { loadPlanningPreferences, savePlanningPreferences, validPlanningPreferences } from '@/system/time/WorkingWindow'
import { useI18n } from '@/system/i18n/useI18n'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
export function PlanningSettings() {
 const {language}=useI18n(), zh=language==='zh'
 const [value,setValue]=useState(loadPlanningPreferences)
 const [message,setMessage]=useState('')
 const save=()=>{
  if(!validPlanningPreferences(value)) { setMessage(zh?'请使用有效时区和工作时间；专注时长为 1–120 分钟，最短时长不能超过默认时长。':'Use a valid timezone and working window; durations must be whole minutes, 1–120, with minimum no greater than default.'); return }
  Promise.resolve().then(()=>savePlanningPreferences(value)).then(()=>setMessage(zh?'已保存':'Saved'),()=>setMessage(zh?'无法保存浏览器偏好设置':'Browser preferences could not be saved'))
 }
 return <Card><h2 className="mb-3 font-semibold">{zh?'规划设置':'Planning settings'}</h2>
  <div className="grid gap-3 sm:grid-cols-2">
   <label>{zh?'默认专注时长（分钟）':'Default focus duration (minutes)'}<input className="block rounded border border-line bg-surface p-2" type="number" min="1" max="120" value={value.focusMinutes} onChange={e=>setValue(v=>({...v,focusMinutes:Number(e.target.value)}))}/></label>
   <label>{zh?'最短有效时长（分钟）':'Minimum useful duration (minutes)'}<input className="block rounded border border-line bg-surface p-2" type="number" min="1" max={value.focusMinutes} value={value.minimumMinutes} onChange={e=>setValue(v=>({...v,minimumMinutes:Number(e.target.value)}))}/></label>
   <label>{zh?'日程时区':'Schedule timezone'}<input className="block rounded border border-line bg-surface p-2" value={value.zone} onChange={e=>setValue(v=>({...v,zone:e.target.value}))}/></label>
   {(['start','end'] as const).map(key=><label key={key}>{key==='start'?(zh?'工作开始':'Working start'):(zh?'工作结束':'Working end')}<input className="block rounded border border-line bg-surface p-2" type="time" value={value[key]} onChange={e=>setValue(v=>({...v,[key]:e.target.value}))}/></label>)}
  </div><p className="my-3 text-sm text-soft">{zh?'这些浏览器偏好设置用于首页、今日和每周回顾。':'These browser preferences apply to Home, Today and Weekly Review.'}</p>
  <Button onClick={save}>{zh?'保存':'Save'}</Button>{message&&<p role="status" className="mt-2">{message}</p>}
 </Card>
}
