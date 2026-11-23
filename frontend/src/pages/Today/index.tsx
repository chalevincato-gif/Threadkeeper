import { useI18n } from '@/system/i18n/useI18n'
import { Link } from 'react-router-dom'
import { useDailyPlan } from './hooks/useDailyPlan'
import { DailyChecklist } from './components/DailyChecklist'
import { useRecommendation } from '@/pages/Dashboard/hooks/useRecommendation'
import { RecommendationPanel } from '@/pages/Dashboard/components/RecommendationPanel'
import { Button } from '@/components/ui/Button'
export default function Today() {
  const {t,language}=useI18n(), zh=language==='zh', page=useDailyPlan(), focus=useRecommendation()
  return <div className="mx-auto max-w-4xl space-y-7">
    <header className="border-b border-line/70 pb-5">
      <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{new Intl.DateTimeFormat(zh?'zh-CN':'en-GB',{dateStyle:'full',timeZone:page.zone}).format(new Date(page.now))}</p>
      <div className="mt-1 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl">{t('today.title')}</h1>
          <p className="mt-2 text-sm text-soft">{zh?'先看固定课程，再把学习任务放进空闲时段。':'Check fixed classes, then fit study tasks into your free time.'}</p>
        </div>
        <Link to="/cozy" className="rounded-full border border-clay/35 px-4 py-2 text-xs font-semibold text-clay transition hover:bg-clay-soft/50">{zh?"去休息一下":"Take a pause"}</Link>
      </div>
    </header>
    <Link to="/rescue" className="inline-block rounded-xl border border-clay/40 px-4 py-2 text-sm text-clay">{zh?'计划有变？调整计划':'Plans changed? Open Rescue Mode'}</Link>
    <RecommendationPanel page={focus}/>
    {page.state.status==='loading' && <p role="status">{t('common.loading')}</p>}
    {page.state.status==='error' && <div role="alert">{zh?"无法加载今天的安排。":"Could not load your day."} <Button onClick={page.reload}>{zh?"重试":"Retry"}</Button></div>}
    <DailyChecklist page={page} focus={focus}/>
  </div>
}
