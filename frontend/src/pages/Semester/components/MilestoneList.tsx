import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { useI18n } from '@/system/i18n/useI18n'
import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
import { orderAcademicLinks } from '../functions/orderAcademicLinks'
export function MilestoneList({data,links,readOnly,busy,onEdit,onComplete,onUnlink}:{data:SemesterJourneyResponse;links:AcademicMilestoneRecord[];readOnly:boolean;busy:boolean;onEdit:(link:AcademicMilestoneRecord)=>void;onComplete:(link:AcademicMilestoneRecord)=>void;onUnlink:(link:AcademicMilestoneRecord)=>void}) {
 const {t}=useI18n()
 return <section aria-labelledby="academic-work-heading" className="space-y-3">
  <h2 id="academic-work-heading" className="text-xl font-semibold">{t('academic.milestones')}</h2>
  <p className="max-w-3xl text-xs leading-relaxed text-soft">{t('academic.groupNote')}</p>
  {!links.length&&<p className="py-5 text-sm text-soft">{t('academic.noMilestones')}</p>}
  <div className="divide-y divide-line">{orderAcademicLinks(links,data.commitments).map(link=>{
   const task=data.commitments.find(item=>item.id===link.commitmentId)
   if(!task)return null
   const course=data.courses.find(c=>c.courseId===link.courseId)
   const forecast=data.forecast.tasks.find(item=>item.commitmentId===task.id)
   const hasStages=data.milestones.some(item=>item.parentId===link.milestoneId)
   const archived=readOnly||!!course?.archived
   return <article key={link.milestoneId} data-academic-task={task.id} className={`flex flex-col items-start justify-between gap-3 py-4 sm:flex-row ${link.parentId?'pl-5':''}`}>
    <div className="w-full min-w-0 flex-1"><Link to={`/commitments/${task.id}`} className="break-words font-medium text-clay underline-offset-4 hover:underline">{task.title}</Link>
     <p className="mt-1 text-xs leading-relaxed text-soft">{course?.code||course?.name} · {t(`academic.${link.kind}`)} · {task.deadline??t('academic.noDate')} · {task.estimatedMinutes?t('academic.minutes',{minutes:task.estimatedMinutes}):t('academic.unknown')} · {t(`priority.${task.priority}`)} · {t(`status.${task.status}`)}</p>
     {hasStages&&<span className="text-xs text-soft">{t('academic.stages')}</span>}
     {forecast?.suggestedStart&&<p className="mt-1 text-xs text-sage">{t('academic.startOn',{date:forecast.suggestedStart})}{forecast.latestStart?' · '+t('academic.latest',{date:forecast.latestStart}):''}</p>}
    </div>
    <div className="flex w-full flex-wrap gap-2 sm:w-auto sm:max-w-[50%]">
     {!archived&&task.status!=='completed'&&task.status!=='cancelled'&&<Button size="sm" disabled={busy} onClick={()=>onComplete(link)}>{t('academic.complete')}</Button>}
     {!archived&&<Button size="sm" disabled={busy} onClick={()=>onEdit(link)}>{t('academic.editMilestone')}</Button>}
     <Link to={`/commitments/${task.id}`} className="rounded-lg px-2 py-1 text-xs text-soft underline">{t('academic.openTask')}</Link>
     {!archived&&<Button size="sm" disabled={busy} onClick={()=>onUnlink(link)}>{t('academic.unlink')}</Button>}
    </div>
   </article>
  })}</div>
 </section>
}
