import {useState} from 'react'
import {useI18n} from '@/system/i18n/useI18n'
import {getWorkspace,selectWorkspace} from '@/system/api/workspace'
export function WorkspaceSwitcher(){
 const {language}=useI18n(),zh=language==='zh',demo=getWorkspace()==='demo'
 const [busy,setBusy]=useState(false),[error,setError]=useState(false)
 const leave=()=>{try{selectWorkspace('personal')}catch{setError(true)}}
 const enter=()=>{
  setBusy(true);setError(false)
  void fetch('/demo-api/listcommitmentsapi',{method:'POST',headers:{'Content-Type':'application/json'},body:'{"keyword":""}',signal:AbortSignal.timeout(6000)})
   .then(async response=>{if(!response.ok)throw Error('demo unavailable');const data=await response.json();if(!Array.isArray(data.commitments))throw Error('demo unavailable');selectWorkspace('demo')})
   .catch(()=>{setError(true);setBusy(false)})
 }
 return <div data-workspace={demo?'demo':'personal'} className={`flex flex-wrap items-center justify-between gap-2 px-4 py-2 text-xs sm:px-7 ${demo?'border-b border-honey/40 bg-honey-soft text-ink':'border-b border-line/50 bg-surface text-soft'}`}>
  <p>{demo?(zh?'示例工作区 · 虚构的大学生活记录，与个人数据完全分开。':'Sample workspace · Fictional university records, separate from your personal data.'):(zh?'个人工作区':'Personal workspace')}</p>
  <button disabled={busy} onClick={()=>demo?leave():enter()} className="rounded-lg border border-current/20 px-3 py-1.5 font-medium disabled:opacity-50">{busy?(zh?'正在打开示例…':'Opening sample…'):demo?(zh?'返回个人工作区':'Return to personal workspace'):(zh?'探索完整示例':'Explore sample workspace')}</button>
  {error&&<p role="alert" className="w-full text-danger">{zh?'无法切换工作区。请检查独立示例服务和浏览器会话存储后重试；个人数据不受影响。':'Could not change workspace. Check the isolated sample service and browser session storage, then retry. Your personal records are unaffected.'}</p>}
 </div>
}
