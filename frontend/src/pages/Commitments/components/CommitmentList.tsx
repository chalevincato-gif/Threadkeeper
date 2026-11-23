import { Link } from 'react-router-dom'
import { StatusBadge } from '@/components/ui/StatusBadge'
import { useI18n } from '@/system/i18n/useI18n'
import type { useCommitments } from '../hooks/useCommitments'

const priorityBar = { high: 'bg-clay', medium: 'bg-honey', low: 'bg-sage' } as const
const priorityDot = { high: 'bg-clay', medium: 'bg-honey', low: 'bg-sage' } as const

export function CommitmentList({page}:{page:ReturnType<typeof useCommitments>}) {
  const {t,language}=useI18n(), zh=language==='zh'
  const due = (deadline: string | null) => {
    if (!deadline) return { text: zh ? '没有截止日期' : 'No due date', tone: 'text-soft' }
    if (!page.today) return { text: deadline, tone: 'text-soft' }
    const days = Math.round((Date.parse(`${deadline.slice(0, 10)}T00:00:00Z`) - Date.parse(`${page.today}T00:00:00Z`)) / 86_400_000)
    if (days < 0) return { text: zh ? `逾期 ${-days} 天` : `${-days}d overdue`, tone: 'text-danger' }
    if (days === 0) return { text: zh ? '今天到期' : 'Due today', tone: 'text-clay' }
    if (days === 1) return { text: zh ? '明天到期' : 'Due tomorrow', tone: 'text-clay' }
    if (days <= 7) return { text: zh ? `还有 ${days} 天` : `In ${days} days`, tone: 'text-ink' }
    return { text: deadline, tone: 'text-soft' }
  }
  return <div className="overflow-hidden rounded-2xl border border-line/70 bg-surface">
    <div className="hidden grid-cols-[1fr_130px_100px_100px_110px] gap-3 border-b border-line px-5 py-3 text-xs font-medium text-soft lg:grid">{(zh?['任务','截止日期','优先级','预计用时','状态']:['Task','Due date','Priority','Estimated time','Status']).map(label=><span key={label}>{label}</span>)}</div>
    {page.visible.map(({commitment:c})=>{
      const deadline = due(c.deadline)
      const completed = c.status === 'completed'
      return <div key={c.id} className={`group relative flex items-center gap-3 border-b border-line/60 py-3.5 pl-4 pr-4 transition-colors last:border-0 hover:bg-muted/35 ${completed ? 'bg-muted/20' : ''}`}>
        <span aria-hidden className={`absolute inset-y-3 left-0 w-[3px] rounded-r-full ${completed ? 'bg-sage/40' : priorityBar[c.priority]}`} />
        <button aria-label={`${completed?(zh?'重新打开':'Reopen'):(zh?'完成':'Complete')} ${c.title}`} disabled={page.busyId===c.id} onClick={()=>void(completed?page.reopen(c.id):page.complete(c.id))}
          className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-full border text-xs transition-all duration-200 ${completed?'border-sage bg-sage text-on-accent':'border-soft/40 hover:scale-110 hover:border-sage'} ${page.busyId===c.id?'opacity-60':''}`}>{completed?'✓':''}</button>
        <Link to={`/commitments/${c.id}`} className="grid min-w-0 flex-1 items-center gap-2 lg:grid-cols-[1fr_130px_100px_100px_110px] lg:gap-3">
          <span className="min-w-0">
            <span className={`block truncate font-medium transition-colors ${completed?'text-soft line-through':'group-hover:text-clay'}`}>{c.title}</span>
            <span className="mt-1 flex flex-wrap items-center gap-1.5 lg:hidden">
              <span className={`text-[11px] ${deadline.tone}`}>{deadline.text}</span>
              <span className="inline-flex items-center gap-1 rounded-full bg-muted px-2 py-0.5 text-[10px] text-soft"><span className={`h-1.5 w-1.5 rounded-full ${priorityDot[c.priority]}`}/>{t(`priority.${c.priority}`)}</span>
              <StatusBadge status={c.status}/>
            </span>
          </span>
          <span className={`hidden text-xs lg:block ${deadline.tone}`}>{deadline.text}</span>
          <span className="hidden items-center gap-1.5 text-xs text-soft lg:inline-flex"><span className={`h-1.5 w-1.5 rounded-full ${priorityDot[c.priority]}`}/>{t(`priority.${c.priority}`)}</span>
          <span className="hidden text-xs text-soft lg:block">{c.estimatedMinutes==null?'—':`${c.estimatedMinutes} ${zh?'分钟':'min'}`}</span>
          <span className="hidden lg:block"><StatusBadge status={c.status}/></span>
        </Link>
      </div>
    })}
  </div>
}
