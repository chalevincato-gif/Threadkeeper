import { Link } from 'react-router-dom'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
import { copy } from '../objects/copy'
import { minutes } from '../functions/presentation'
export function PersonalOverview({data,zh}:{data:StudyIntelligenceResponse;zh:boolean}){
 const c=copy[zh?'zh':'en']
 return <section className="space-y-4 rounded-3xl border border-clay/30 bg-clay-soft/30 p-5 sm:p-7" aria-label={c.overview}>
  <div className="flex flex-wrap items-center justify-between gap-3"><h2 className="font-display text-2xl">{data.sessionCount?c.overview:c.insufficient}</h2><span className="rounded-full bg-surface px-3 py-1 text-xs text-soft">{data.capacityReady?c.supported:c.small}</span></div>
  {!data.sessionCount&&<p className="max-w-2xl text-sm leading-relaxed">{c.empty} <Link to="/today" className="text-clay underline">{c.start}</Link></p>}
  <dl className="grid grid-cols-2 gap-x-5 gap-y-6 lg:grid-cols-4">{[[c.recorded,minutes(data.totalMinutes)],[c.active,`${data.activeDays} / ${data.historyDays}`],[c.median,minutes(data.medianSessionMinutes)],[c.gap,data.averageEstimateErrorPercent===null?'—':`${Math.round(data.averageEstimateErrorPercent)}%`]].map(([label,value])=><div key={label}><dt className="text-xs text-soft">{label}</dt><dd className="mt-1 font-display text-3xl tabular-nums">{value}</dd></div>)}</dl>
  <p className="text-xs text-soft">{data.historyDays} {c.coverage} · {data.estimateSamples} {c.samples} · {data.frozenSamples} {c.frozen}</p>
  <p className="max-w-4xl text-sm leading-relaxed text-soft">{c.limits}</p>
  {data.activeSessionCount>0&&<p role="status" className="text-sm text-clay">{c.activeWarning}</p>}
 </section>
}
