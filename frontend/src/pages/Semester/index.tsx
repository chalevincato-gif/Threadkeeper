import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Modal } from '@/components/ui/Modal'
import { Notice } from '@/components/ui/Notice'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { useI18n } from '@/system/i18n/useI18n'
import type { APIMessage } from '@/system/api/APIMessage'
import { SaveSemesterAPI } from '@/apis/academics/SaveSemesterAPI'
import { SaveAcademicCourseAPI } from '@/apis/academics/SaveAcademicCourseAPI'
import { ArchiveSemesterAPI } from '@/apis/academics/ArchiveSemesterAPI'
import { ArchiveAcademicCourseAPI } from '@/apis/academics/ArchiveAcademicCourseAPI'
import { UnlinkAcademicMilestoneAPI } from '@/apis/academics/UnlinkAcademicMilestoneAPI'
import { CompleteCommitmentAPI } from '@/apis/commitments/CompleteCommitmentAPI'
import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
import type { AcademicCourseRecord } from '@/objects/academics/AcademicCourseRecord'
import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import { useSemesterJourney } from './hooks/useSemesterJourney'
import { semesterStatus, elapsedPercent, preferredSemester } from './functions/semester'
import { SemesterForm } from './components/SemesterForm'
import { CourseForm } from './components/CourseForm'
import { MilestoneForm } from './components/MilestoneForm'
import { MilestoneList } from './components/MilestoneList'
import { AcademicCalendar } from './components/AcademicCalendar'
import { ForecastPanel } from './components/ForecastPanel'
type Dialog = {kind:'semester';record?:SemesterRecord}|{kind:'course';record?:AcademicCourseRecord}|{kind:'milestone';course:AcademicCourseRecord;record?:AcademicMilestoneRecord}
const colours={sage:'border-sage/50 bg-sage-soft/30',clay:'border-clay/50 bg-clay-soft/30',info:'border-info/50 bg-info-soft/30',honey:'border-honey/50 bg-honey-soft/30'}
export default function Semester() {
 const {t,language}=useI18n()
 const page=useSemesterJourney()
 const [dialog,setDialog]=useState<Dialog|null>(null)
 const data=page.state.kind==='ready'?page.state.data:null
 const semester=data?.semesters.find(s=>s.semesterId===page.selected)??(data?preferredSemester(data.semesters,data.today):undefined)
 const courses=data?.courses.filter(c=>c.semesterId===semester?.semesterId)??[]
 const course=courses.find(c=>c.courseId===page.course)
 const links=data?.milestones.filter(link=>courses.some(c=>c.courseId===link.courseId)&&(!course||link.courseId===course.courseId))??[]
 const tasks=data?.commitments.filter(task=>links.some(link=>link.commitmentId===task.id))??[]
 const leaves=tasks.filter(task=>!data?.milestones.some(child=>links.find(link=>link.commitmentId===task.id)?.milestoneId===child.parentId)&&task.status!=='cancelled')
 const completed=leaves.filter(task=>task.status==='completed').length
 const locked=page.busy||page.uncertain
 const saved=(request:APIMessage<unknown>)=>{setDialog(null);if(request instanceof SaveSemesterAPI)page.select(request.semesterId);if(request instanceof SaveAcademicCourseAPI)page.selectCourse(request.courseId)}
 const save=(request:APIMessage<unknown>)=>{void page.save(request).then(ok=>{if(ok)saved(request)})}
 const retry=()=>{void page.retry().then(request=>{if(request)saved(request)})}
 return <div className="space-y-7">
  <header className="flex flex-wrap items-end justify-between gap-4 border-b border-line/70 pb-5"><div className="min-w-0"><p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language==='zh'?'学期旅程':'Semester journey'}</p><h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('academic.title')}</h1><p className="mt-2 max-w-2xl text-sm leading-relaxed text-soft">{t('academic.intro')}</p></div><Button disabled={locked} variant="primary" onClick={()=>setDialog({kind:'semester'})}>{t('academic.newSemester')}</Button></header>
  <Link to="/rescue" className="inline-block rounded-xl border border-clay/40 px-4 py-2 text-sm text-clay">{language==='zh'?'计划有变？调整计划':'Plans changed? Open Rescue Mode'}</Link>
  {page.state.kind==='loading'&&<p role="status">{t('common.loading')}</p>}
  {(page.state.kind==='error'||page.state.kind==='ready'&&page.state.stale)&&<div className="space-y-3"><Notice tone="error">{t('academic.error')}</Notice><Button onClick={()=>void page.refresh()}>{t('academic.retry')}</Button><Link to="/semester" className="ml-3 text-clay underline">{t('academic.allCourses')}</Link></div>}
  {page.error&&<Notice tone="error">{page.error}</Notice>}{page.uncertain&&<Button disabled={page.busy} onClick={retry}>{t('academic.retrySave')}</Button>}
  {data&&!semester&&<div className="rounded-2xl border border-dashed border-line bg-surface px-6 py-10 text-center"><Mascot mood="curious" className="mx-auto h-16 w-16"/><p className="mt-4 max-w-md text-sm text-soft mx-auto">{t('academic.empty')}</p><Button className="mt-4" variant="primary" disabled={locked} onClick={()=>setDialog({kind:'semester'})}>{t('academic.newSemester')}</Button></div>}
  {data&&semester&&<>
   <section className="space-y-4 rounded-2xl border border-line/70 bg-surface p-5 sm:p-6">
    <div className="flex flex-wrap items-end justify-between gap-3"><label className="min-w-0 text-sm">{t('academic.semester')}<select aria-label={t('academic.semester')} value={semester.semesterId} onChange={e=>{const found=data.semesters.find(s=>s.semesterId===e.target.value);if(found)page.select(found.semesterId)}} className="mt-1 block max-w-full rounded-lg border border-line p-2">{data.semesters.map(s=><option key={s.semesterId} value={s.semesterId}>{s.name}{s.archived?' · '+t('academic.archived'):''}</option>)}</select></label><span className="rounded-full bg-sage-soft px-3 py-1 text-xs text-sage">{t(`academic.${semesterStatus(semester,data.today)}`)}</span>
     <div className="flex flex-wrap gap-2">{!semester.archived&&<><Button disabled={locked} onClick={()=>setDialog({kind:'semester',record:semester})}>{t('academic.editSemester')}</Button><Button disabled={locked} onClick={()=>{if(confirm(t('academic.archiveConfirm')))save(new ArchiveSemesterAPI(semester.semesterId,semester.version))}}>{t('academic.archive')}</Button></>}<Button disabled={page.checking} onClick={()=>void page.refresh()}>{t('academic.refresh')}</Button></div>
    </div>
    <p className="text-sm text-soft">{semester.startDate} → {semester.endDate} · {semester.zoneId}</p>
    <div className="grid gap-4 sm:grid-cols-2"><div><p className="mb-2 text-xs text-soft">{t('academic.elapsed')} · {elapsedPercent(semester,data.today)}%</p><progress aria-label={t('academic.elapsed')} value={elapsedPercent(semester,data.today)} max={100} className="h-2 w-full appearance-none overflow-hidden rounded-full bg-muted accent-sage [&::-webkit-progress-bar]:bg-muted [&::-webkit-progress-value]:bg-sage [&::-moz-progress-bar]:bg-sage"/></div><div><p className="mb-2 text-xs text-soft">{t('academic.summary',{completed,total:leaves.length})}</p><progress aria-label={t('academic.tasksDone')} value={completed} max={Math.max(1,leaves.length)} className="h-2 w-full appearance-none overflow-hidden rounded-full bg-muted accent-clay [&::-webkit-progress-bar]:bg-muted [&::-webkit-progress-value]:bg-clay [&::-moz-progress-bar]:bg-clay"/></div></div>
    {semester.archived&&<p className="text-xs text-soft">{t('academic.archiveHint')}</p>}
   </section>
   <section className="space-y-3"><div className="flex flex-wrap items-center justify-between gap-3"><h2 className="text-xl font-semibold">{t('academic.courses')}</h2>{!semester.archived&&<Button disabled={locked} onClick={()=>setDialog({kind:'course'})}>{t('academic.newCourse')}</Button>}</div>
    <Button size="sm" onClick={()=>page.selectCourse(null)}>{t('academic.allCourses')}</Button>
    {!courses.length&&<p className="text-sm text-soft">{t('academic.noCourses')}</p>}
    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">{courses.map(c=><article key={c.courseId} className={`min-w-0 space-y-3 rounded-xl border p-4 ${colours[c.colour]}`}>
     <button type="button" aria-pressed={course?.courseId===c.courseId} onClick={()=>page.selectCourse(c.courseId)} className="w-full break-words text-left"><span className="block font-semibold">{c.name}</span><span className="mt-1 block text-xs text-soft">{c.code} · {c.lecturer}{c.archived?' · '+t('academic.archived'):''}</span></button>
     {!semester.archived&&!c.archived&&<div className="flex flex-wrap gap-2"><Button size="sm" disabled={locked} onClick={()=>setDialog({kind:'course',record:c})}>{t('academic.editCourse')}</Button><Button size="sm" disabled={locked} onClick={()=>{if(confirm(t('academic.archiveConfirm')))save(new ArchiveAcademicCourseAPI(c.courseId,c.version))}}>{t('academic.archive')}</Button></div>}
    </article>)}</div>
   </section>
   {course&&<div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-muted/50 p-4"><div><h2 className="font-semibold">{course.name}</h2><p className="text-sm text-soft">{course.code} · {course.lecturer}</p></div>{!semester.archived&&!course.archived&&<Button disabled={locked} variant="primary" onClick={()=>setDialog({kind:'milestone',course})}>{t('academic.newMilestone')}</Button>}</div>}
   {!course&&!semester.archived&&courses.some(c=>!c.archived)&&<label className="block text-sm">{t('academic.course')}<select defaultValue="" onChange={e=>{const found=courses.find(c=>c.courseId===e.target.value);if(found){page.selectCourse(found.courseId);setDialog({kind:'milestone',course:found})}}} className="ml-3 max-w-full rounded-lg border border-line p-2"><option value="">{t('academic.newMilestone')}</option>{courses.filter(c=>!c.archived).map(c=><option key={c.courseId} value={c.courseId}>{c.name}</option>)}</select></label>}
   <MilestoneList data={data} links={links} readOnly={semester.archived} busy={locked} onEdit={record=>{const c=courses.find(item=>item.courseId===record.courseId);if(c)setDialog({kind:'milestone',course:c,record})}} onComplete={link=>save(new CompleteCommitmentAPI(link.commitmentId))} onUnlink={link=>{if(confirm(t('academic.unlinkConfirm')))save(new UnlinkAcademicMilestoneAPI(link.milestoneId,link.version))}}/>
   <AcademicCalendar key={'calendar-'+semester.semesterId} semester={semester} today={data.today} tasks={tasks}/>
   {semester.endDate>=data.today?<ForecastPanel key={'forecast-'+semester.semesterId} data={data} budget={page.budget} onBudget={page.setBudget} studyDays={page.studyDays} onStudyDays={page.setStudyDays}/>:<p className="text-sm text-soft">{t('academic.past')}</p>}
  </>}
  {dialog&&<Modal title={t(dialog.kind==='semester'?(dialog.record?'academic.editSemester':'academic.newSemester'):dialog.kind==='course'?(dialog.record?'academic.editCourse':'academic.newCourse'):dialog.record?'academic.editMilestone':'academic.newMilestone')} onClose={()=>{if(!page.busy)setDialog(null)}}>
   {dialog.kind==='semester'&&<SemesterForm record={dialog.record} busy={locked} onSave={save}/>}
   {dialog.kind==='course'&&semester&&<CourseForm semesterId={semester.semesterId} record={dialog.record} busy={locked} onSave={save}/>}
   {dialog.kind==='milestone'&&data&&<MilestoneForm data={data} course={dialog.course} record={dialog.record} busy={locked} onSave={save}/>}
   {page.error&&<p role="alert" className="mt-4 text-sm text-danger">{page.error}</p>}
   {page.uncertain&&<Button disabled={page.busy} onClick={retry}>{t('academic.retrySave')}</Button>}
  </Modal>}
 </div>
}
