import { useEffect, useRef, useState } from 'react'
import { ExportPersonalDataAPI } from '@/apis/system/ExportPersonalDataAPI'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
import { useI18n } from '@/system/i18n/useI18n'
export function DataExport() {
 const {language, t} = useI18n()
 const zh=language==='zh'
 const [busy,setBusy]=useState(false)
 const [error,setError]=useState('')
 const [ready,setReady]=useState<{url:string;filename:string}|null>(null)
 const retainedUrl=useRef<string|null>(null)
 useEffect(()=>()=>{if(retainedUrl.current)URL.revokeObjectURL(retainedUrl.current)},[])
 const download=() => {
  if(busy)return
  setBusy(true);setError('')
  const preferences=loadPlanningPreferences()
  void new ExportPersonalDataAPI().send().then(data => {
   const blob=new Blob([JSON.stringify({...data,workingWindowPreferences:{zone:preferences.zone,start:preferences.start,end:preferences.end},planningPreferences:preferences},null,2)],{type:'application/json'})
   const url=URL.createObjectURL(blob)
   const filename=`threadkeeper-personal-data-v${data.schemaVersion}-${new Date().toISOString().slice(0,10)}.json`
   if(retainedUrl.current)URL.revokeObjectURL(retainedUrl.current)
   retainedUrl.current=url;setReady({url,filename})
   const link=document.createElement('a');link.href=url;link.download=filename;document.body.appendChild(link);link.click();link.remove()
  }).catch((e: unknown)=>setError(e instanceof Error?e.message:String(e))).finally(()=>setBusy(false))
 }
 return <section className="rounded-2xl border border-line bg-surface p-5 space-y-3"><h2 className="text-lg font-semibold">{zh?'导出个人数据':'Export personal data'}</h2><p>{t('rewards.export')}</p><button className="rounded-xl border border-line px-4 py-2" disabled={busy} onClick={download}>{busy?(zh?'导出中…':'Exporting…'):(zh?'下载 JSON':'Download JSON')}</button>{ready&&<p><a href={ready.url} download={ready.filename} className="text-clay underline">{zh?'保存 JSON 文件':'Save JSON file'}</a></p>}{error&&<p role="alert">{error}</p>}</section>
}
