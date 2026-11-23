import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'
export type Filter = 'all' | 'today' | 'upcoming' | 'completed'
export const filters = [ {id:'all',label:'All'}, {id:'today',label:'Today'}, {id:'upcoming',label:'Upcoming'}, {id:'completed',label:'Completed'} ] as const
export function matches(view: CommitmentWithRisk, filter: Filter, today: string): boolean {
  const task=view.commitment, open=task.status!=='completed' && task.status!=='cancelled'
  switch(filter) {
    case 'today': return open && ((task.deadline!==null && task.deadline<=today) || task.nextActionDate===today)
    case 'upcoming': return open && task.deadline!==null && task.deadline>today
    case 'completed': return task.status==='completed'
    default: return true
  }
}
