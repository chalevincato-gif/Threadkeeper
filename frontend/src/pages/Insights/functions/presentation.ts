import type { StudyRecommendation,StudyPeriodName } from '@/objects/insights/StudyIntelligenceResponse'
import { copy } from '../objects/copy'
export function recommendationText(r:StudyRecommendation,zh:boolean):string {
 const c=copy[zh?'zh':'en']
 const templates={category_adjustment:c.categoryRecommendation,session_consistency:c.consistencyRecommendation,recorded_period:c.periodRecommendation,weekly_overload:c.overloadRecommendation,unrecorded_free_time:c.freeRecommendation,repeated_postponement:c.postponeRecommendation,start_earlier:c.earlierRecommendation,blocked_work:c.blockedRecommendation,habit_change:c.habitRecommendation}
 const subject=['morning','afternoon','evening','night'].includes(r.subject??'')?c[r.subject as StudyPeriodName]:r.subject||c.uncategorised
 return templates[r.kind].replaceAll('{subject}',subject).replaceAll('{value}',String(Math.round(r.value))).replaceAll('{comparison}',String(Math.round(r.comparison??0))).replaceAll('{sample}',String(r.sampleSize))
}
export function minutes(value:number|null):string {return value===null?'—':value<60?`${Math.round(value)}m`:`${(value/60).toFixed(1)}h`}
export function sparkline(values:readonly number[]):string {const max=Math.max(1,...values);return values.map((n,i)=>`${8+i*284/Math.max(1,values.length-1)},${80-n/max*64}`).join(' ')}
