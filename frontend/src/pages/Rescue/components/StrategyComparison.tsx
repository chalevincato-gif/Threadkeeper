import type { RescuePage } from '../hooks/useRescue'
import { copy } from '../objects/copy'
export function StrategyComparison({page,zh}:{page:RescuePage;zh:boolean}) {
 const c=copy[zh?'zh':'en']
 return <section className="grid gap-3 md:grid-cols-3" aria-label={c.revised}>{page.data?.strategies.map(plan=><button key={plan.strategy} type="button" disabled={page.busy} aria-pressed={page.strategy===plan.strategy} onClick={()=>page.switchStrategy(plan.strategy)} className={`space-y-3 rounded-2xl border p-5 text-left ${page.strategy===plan.strategy?'border-clay bg-clay-soft/40':'border-line bg-surface'}`}>
  <h2 className="font-semibold">{c[plan.strategy]}</h2><p className="text-sm text-soft">{plan.strategy==='deadline_first'?c.deadlineWhy:plan.strategy==='dependency_first'?c.dependencyWhy:c.balancedWhy}</p>
  <dl className="grid grid-cols-2 gap-2 text-sm"><dt>{c.allocated}</dt><dd>{plan.forecast.allocations.reduce((n,a)=>n+a.minutes,0)}m</dd><dt>{c.unfit}</dt><dd>{plan.forecast.tasks.reduce((n,t)=>n+t.unallocatedMinutes,0)}m</dd><dt>{c.unknown}</dt><dd>{plan.forecast.unknownEstimates}</dd></dl>
 </button>)}</section>
}
