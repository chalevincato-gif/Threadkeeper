import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { RescuePreview } from '@/objects/academics/RescuePreview'
export function dependencyChains(id:CommitmentId,data:RescuePreview,seen:readonly CommitmentId[]=[]):string[] {
 const title=data.commitments.find(t=>t.id===id)?.title??id
 const blockers=data.dependencies.filter(d=>d.commitmentId===id&&data.commitments.some(t=>t.id===d.blockingCommitmentId&&!['completed','cancelled'].includes(t.status)))
 if(seen.includes(id)||!blockers.length)return [title]
 return blockers.flatMap(d=>dependencyChains(d.blockingCommitmentId,data,[...seen,id]).map(path=>path+' → '+title))
}
