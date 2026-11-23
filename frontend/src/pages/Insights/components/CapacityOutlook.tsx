import { Link } from 'react-router-dom'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
import { copy } from '../objects/copy'
import { minutes } from '../functions/presentation'
export function CapacityOutlook({data,zh}:{data:StudyIntelligenceResponse;zh:boolean}){
 const c=copy[zh?'zh':'en']
 return <section className="space-y-4 rounded-3xl border border-line bg-surface p-5 sm:p-6"><div className="flex flex-wrap justify-between gap-3"><h2 className="font-display text-2xl">{c.capacity}</h2><div className="flex flex-wrap gap-3 text-xs"><Link to="/semester" className="text-clay underline">{c.semester}</Link><Link to="/rescue" className="text-clay underline">{c.rescue}</Link></div></div><p className="max-w-3xl text-sm text-soft">{c.capacityHint}</p>
  <p className="text-sm">{c.baseline}: <strong>{minutes(data.dailyBaselineMinutes)}</strong> · {c.used}: {data.budgetUsed}m</p>
  <p className="text-xs text-soft">{zh?'预测采用周一至周五，工作时段来自设置。可在学期旅程或调整计划中选择其他学习日。':'Forecast assumes Monday–Friday, using the working window in Settings. Choose other study days in Semester Journey or Rescue.'}</p>
  {(!data.capacityReady||(data.dailyBaselineMinutes??0)<15)&&<p className="rounded-xl bg-honey-soft/40 p-3 text-sm">{c.fallback}</p>}
  <div className="grid gap-4 md:grid-cols-2">{data.forecast.weeks.map(week=>{const recent=(data.dailyBaselineMinutes??0)*7,max=Math.max(1,week.dueMinutes,week.capacityMinutes,recent);return <article data-workload-week key={week.startDate} className={`space-y-3 rounded-2xl border p-4 ${week.overloaded?'border-clay/40 bg-clay-soft/20':'border-line bg-muted/30'}`}><h3 className="font-semibold">{week.startDate}</h3>{[[c.due,week.dueMinutes],[c.available,week.capacityMinutes],[c.recent,recent]].map(([label,value])=><div key={label}><p className="mb-1 flex justify-between gap-2 text-xs"><span>{label}</span><span>{minutes(Number(value))}</span></p><meter aria-label={String(label)+' '+week.startDate} min={0} max={max} value={Number(value)} className="block h-3 w-full accent-clay"/></div>)}</article>})}</div>
  <p className="text-sm text-clay">{c.unfit}: {minutes(data.forecast.tasks.reduce((n,t)=>n+t.unallocatedMinutes,0))} · {data.forecast.unknownEstimates} {c.unknown} · {data.forecast.unknownDeadlines} {zh?'项任务缺少截止日期':'tasks have no deadline'}</p>
  <details className="text-xs text-soft"><summary className="cursor-pointer">{zh?'计划与实际记录的边界':'Planned versus recorded: what we can compare'}</summary><p className="mt-2">{c.reconstructed} {zh?'未保存过去的计划分钟数，无法计算历史计划完成率。上方比较的是未来已知工作量与近期记录基线，不是过去计划的达成情况。':'Historical planned minutes were not saved, so a historical plan-completion rate cannot be calculated. Above, future known workload is compared with recent recordings; it is not a claim about past plan adherence.'}</p></details>
 </section>
}
