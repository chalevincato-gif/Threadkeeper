import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'

export function orderAcademicLinks(links:readonly AcademicMilestoneRecord[],tasks:readonly CommitmentRecord[]):AcademicMilestoneRecord[] {
  const deadlines=new Map(tasks.map(task=>[task.id,task.deadline??'9999-12-31']))
  const compare=(a:AcademicMilestoneRecord,b:AcademicMilestoneRecord)=>
    (deadlines.get(a.commitmentId)??'9999-12-31').localeCompare(deadlines.get(b.commitmentId)??'9999-12-31')||a.milestoneId.localeCompare(b.milestoneId)
  return links.filter(link=>!link.parentId||!links.some(parent=>parent.milestoneId===link.parentId)).toSorted(compare)
    .flatMap(root=>[root,...links.filter(child=>child.parentId===root.milestoneId).toSorted(compare)])
}
