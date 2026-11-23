import { Link } from 'react-router-dom'
import { useI18n } from '@/system/i18n/useI18n'
import { Notice } from '@/components/ui/Notice'
import { Button } from '@/components/ui/Button'
import { useRescue } from './hooks/useRescue'
import { copy } from './objects/copy'
import { ScenarioPanel } from './components/ScenarioPanel'
import { StrategyComparison } from './components/StrategyComparison'
import { RecoveryTimeline } from './components/RecoveryTimeline'
import { ConfirmationPanel } from './components/ConfirmationPanel'
export default function Rescue() {
 const {language}=useI18n(),zh=language==='zh',c=copy[zh?'zh':'en'],page=useRescue()
 return <div className="space-y-6">
  <header className="border-b border-line pb-5"><h1 className="font-display text-2xl sm:text-3xl">{c.title}</h1><p className="mt-2 text-sm text-soft">{c.intro}</p><p className="mt-2 text-xs text-soft">{c.source}</p></header>
  {page.error&&<Notice tone="error">{page.error} {c.error}<p className="mt-2 text-xs">{zh?'请确认已部署当前后端和架构 10；个人数据库不会自动升级。':'Check that the current backend and schema 10 are deployed; the personal database is never upgraded automatically.'}</p><Button onClick={page.simulate}>{zh?'重试情景':'Retry scenario'}</Button></Notice>}
  {page.busy&&<p role="status">{c.loading}</p>}
  {page.stage==='applied'?<section className="space-y-4 rounded-2xl border border-sage bg-sage-soft/30 p-5"><p role="status">{c.success}</p><p className="text-sm">{c.appliedNote}</p><Link to="/schedule" className="text-clay underline">{c.calendar}</Link><Button className="ml-3" onClick={page.restart}>{c.refresh}</Button></section>:<>
   <ScenarioPanel page={page} zh={zh}/>
   {page.data&&!page.data.commitments.some(t=>!['completed','cancelled'].includes(t.status))&&<p className="text-soft">{c.empty}</p>}
   {page.data&&page.stage==='preview'&&<><StrategyComparison page={page} zh={zh}/><RecoveryTimeline page={page} zh={zh}/></>}
   {(page.stage==='confirm'||page.stage==='uncertain')&&page.pending&&<ConfirmationPanel page={page} zh={zh}/>}
  </>}
 </div>
}
