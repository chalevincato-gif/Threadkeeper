import { Link } from 'react-router-dom'
import type { StudyIntelligenceResponse } from '@/objects/insights/StudyIntelligenceResponse'
import { copy } from '../objects/copy'
import { recommendationText } from '../functions/presentation'
export function PersonalRecommendations({data,zh}:{data:StudyIntelligenceResponse;zh:boolean}){
 const c=copy[zh?'zh':'en']
 return <section className="space-y-4 rounded-3xl border border-sage/30 bg-sage-soft/15 p-5 sm:p-6"><h2 className="font-display text-2xl">{c.recommendations}</h2>{!data.recommendations.length?<p className="text-sm text-soft">{c.noRecommendations}</p>:<div className="grid gap-3 md:grid-cols-2">{data.recommendations.map((r,index)=><article data-study-recommendation key={r.kind+':'+index} className="space-y-3 rounded-2xl border border-line/60 bg-surface p-4"><p className="text-sm leading-relaxed">{recommendationText(r,zh)}</p><p className="text-xs text-soft">{c.why}: {r.sampleSize} {c.observations} · {data.startDate} → {data.endDate}</p>{r.commitmentId&&<Link to={'/commitments/'+r.commitmentId} className="inline-block text-xs text-clay underline">{zh?'查看任务':'Inspect task'}</Link>}</article>)}</div>}</section>
}
