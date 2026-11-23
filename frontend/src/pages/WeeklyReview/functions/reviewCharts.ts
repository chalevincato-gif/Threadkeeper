import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { FocusReviewResponse } from '@/objects/insights/apiTypes/FocusReviewResponse'
export function workload(tasks: CommitmentRecord[]) {
  const open=tasks.filter(c=>!['completed','cancelled'].includes(c.status))
  return open.reduce<{label:string;minutes:number}[]>((acc,c)=>c.estimatedMinutes==null?acc:
    acc.some(v=>v.label===c.area)?acc.map(v=>v.label===c.area?{...v,minutes:v.minutes+c.estimatedMinutes!}:v):[...acc,{label:c.area,minutes:c.estimatedMinutes}],[])
    .sort((a,b)=>b.minutes-a.minutes)
}
export function estimatePairs(data: FocusReviewResponse) {
  return data.commitments.filter(c=>c.completed && c.estimatedMinutes!=null && c.actualMinutes>0).slice(0,6)
}
