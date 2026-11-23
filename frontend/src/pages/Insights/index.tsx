import { useI18n } from '@/system/i18n/useI18n'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { copy } from './objects/copy'
import { useStudyIntelligence } from './hooks/useStudyIntelligence'
import { PersonalOverview } from './components/PersonalOverview'
import { StudyRhythm } from './components/StudyRhythm'
import { EstimateLearning } from './components/EstimateLearning'
import { CapacityOutlook } from './components/CapacityOutlook'
import { PlanningPatterns } from './components/PlanningPatterns'
import { PersonalRecommendations } from './components/PersonalRecommendations'
export default function Insights(){
 const {language}=useI18n(),zh=language==='zh',c=copy[zh?'zh':'en'],page=useStudyIntelligence()
 const data=page.state.kind==='ready'?page.state.data:null
 return <div className="space-y-6"><header className="space-y-4 border-b border-line pb-5"><p className="text-xs uppercase tracking-widest text-clay">{c.intro}</p><h1 className="font-display text-2xl sm:text-3xl">{c.title}</h1><p className="text-sm text-soft">{c.description}</p>
  <div className="flex flex-wrap items-end gap-3"><label className="text-xs">{c.history}<select aria-label={c.history} value={page.historyDays} onChange={e=>page.setHistoryDays(Number(e.target.value))} className="mt-1 block rounded-lg border border-line bg-surface p-2">{[14,28,56,84].map(n=><option key={n} value={n}>{n} {c.days}</option>)}</select></label><label className="text-xs">{c.timezone}<select aria-label={c.timezone} value={page.zone} onChange={e=>page.setZone(e.target.value)} className="mt-1 block max-w-full rounded-lg border border-line bg-surface p-2">{[...new Set([page.zone,'Asia/Shanghai','UTC','America/New_York','Europe/London'])].map(zone=><option key={zone}>{zone}</option>)}</select></label><label className="text-xs">{c.budget}<select aria-label={c.budget} value={page.budget} onChange={e=>page.setBudget(Number(e.target.value))} className="mt-1 block rounded-lg border border-line bg-surface p-2">{[30,60,90,120,180,240].map(n=><option key={n}>{n}</option>)}</select></label><Button onClick={()=>void page.refresh()}>{c.refresh}</Button></div></header>
  {page.state.kind==='loading'&&<p role="status">{c.loading}</p>}
  {page.state.kind==='error'&&<Notice tone="error">{c.error} {page.state.message}<p className="mt-2 text-xs">{zh?'请确认后端为当前版本且数据库已明确升级至架构 10。不会自动迁移或用示例替代个人记录。':'Check that the current backend and schema 10 have been deployed. Personal records are never replaced with samples and migrations are never automatic.'}</p><Button onClick={()=>void page.refresh()}>{c.retry}</Button></Notice>}
  {data&&<><PersonalOverview data={data} zh={zh}/><PersonalRecommendations data={data} zh={zh}/><StudyRhythm data={data} zh={zh} selectedDate={page.selectedDate} onSelect={page.setSelectedDate}/><EstimateLearning data={data} zh={zh}/><CapacityOutlook data={data} zh={zh}/><PlanningPatterns data={data} zh={zh}/><details className="rounded-2xl border border-line bg-surface p-4 text-sm text-soft"><summary className="cursor-pointer">{c.method}</summary><p className="mt-3">{c.methodHint}</p><p className="mt-2">{c.confidence}</p><p className="mt-2">{c.reconstructed}</p><p className="mt-2 text-xs">{data.methodVersion} · {data.zoneId} · {data.startDate} → {data.endDate}</p></details></>}
 </div>
}
