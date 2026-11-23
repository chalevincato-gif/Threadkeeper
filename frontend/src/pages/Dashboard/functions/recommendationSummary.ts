import type { PlanningCandidate } from '@/objects/planning/PlanningResponse'
export function recommendationSummary(candidate: PlanningCandidate, language: 'en'|'zh'): string {
  const zh=language==='zh'
  if(candidate.reasons.includes('Overdue commitment'))return zh?'这项任务已经逾期。先用一小段时间推进它。':'This is overdue. A short session can move it forward.'
  if(candidate.commitment.deadline)return zh?`截止日期是 ${candidate.commitment.deadline}。现在开始一小步。`:`Due ${candidate.commitment.deadline}. Make a little progress now.`
  return zh?'这是一个适合空闲时间的起点。':'A manageable next step for the time you have.'
}
