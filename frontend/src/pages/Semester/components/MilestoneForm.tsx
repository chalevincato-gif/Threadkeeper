import { useState } from 'react'
import { Button } from '@/components/ui/Button'
import { CreateAcademicMilestoneAPI } from '@/apis/academics/CreateAcademicMilestoneAPI'
import { EditAcademicMilestoneAPI } from '@/apis/academics/EditAcademicMilestoneAPI'
import { toAcademicMilestoneId } from '@/objects/academics/AcademicMilestoneId'
import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
import type { AcademicCourseRecord } from '@/objects/academics/AcademicCourseRecord'
import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import { academicKinds } from '@/objects/academics/AcademicKind'
import type { AcademicKind } from '@/objects/academics/AcademicKind'
import type { Priority } from '@/objects/commitments/Priority'
import { useI18n } from '@/system/i18n/useI18n'
export function MilestoneForm({data,course,record,busy,onSave}:{data:SemesterJourneyResponse;course:AcademicCourseRecord;record?:AcademicMilestoneRecord;busy:boolean;onSave:(request:CreateAcademicMilestoneAPI|EditAcademicMilestoneAPI)=>void}) {
 const {t}=useI18n()
 const [id]=useState(()=>record?.milestoneId??toAcademicMilestoneId(crypto.randomUUID()))
 const [mode,setMode]=useState<'new'|'existing'>('new')
 const unlinked=data.commitments.filter(task=>!data.milestones.some(link=>link.commitmentId===task.id))
 const roots=data.milestones.filter(link=>link.courseId===course.courseId&&!link.parentId&&link.milestoneId!==record?.milestoneId)
 return <form onSubmit={event=>{
   event.preventDefault();const f=new FormData(event.currentTarget);const kind=String(f.get('kind')) as AcademicKind
   const parent=f.get('parentId')?toAcademicMilestoneId(String(f.get('parentId'))):null
   if(record)onSave(new EditAcademicMilestoneAPI(id,kind,parent,record.version))
   else onSave(new CreateAcademicMilestoneAPI(id,course.courseId,kind,parent,mode==='existing'?toCommitmentId(String(f.get('commitmentId'))):null,
    mode==='new'?{title:String(f.get('title')),priority:String(f.get('priority')) as Priority,deadline:String(f.get('deadline'))||null,estimatedMinutes:f.get('estimate')?Number(f.get('estimate')):null}:null))
 }}>
  <fieldset disabled={busy} className="space-y-4">
   {!record&&<><label className="block text-sm">{t('academic.newMilestone')}<select value={mode} onChange={e=>setMode(e.target.value as 'new'|'existing')} className="mt-1 w-full rounded-lg border border-line p-3"><option value="new">{t('academic.newTask')}</option><option value="existing">{t('academic.existingTask')}</option></select></label>
    {mode==='existing'?<label className="block text-sm">{t('academic.existingTask')}<select name="commitmentId" required className="mt-1 w-full rounded-lg border border-line p-3"><option value="">{t('academic.none')}</option>{unlinked.map(task=><option key={task.id} value={task.id}>{task.title}</option>)}</select></label>:<>
     <label className="block text-sm">{t('academic.taskTitle')}<input name="title" required maxLength={200} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
     <label className="block text-sm">{t('academic.due')}<input name="deadline" type="date" className="mt-1 w-full rounded-lg border border-line p-3"/></label>
     <div className="grid grid-cols-2 gap-3"><label className="text-sm">{t('academic.importance')}<select name="priority" defaultValue="medium" className="mt-1 w-full rounded-lg border border-line p-3">{(['low','medium','high'] as const).map(value=><option key={value} value={value}>{t(`priority.${value}`)}</option>)}</select></label>
      <label className="min-w-0 text-sm">{t('academic.estimate')}<input name="estimate" type="number" min={1} max={10080} step={1} className="mt-1 w-full rounded-lg border border-line p-3"/></label></div>
    </>}
   </>}
   <label className="block text-sm">{t('academic.kind')}<select name="kind" defaultValue={record?.kind??'assignment'} className="mt-1 w-full rounded-lg border border-line p-3">{academicKinds.map(kind=><option key={kind} value={kind}>{t(`academic.${kind}`)}</option>)}</select></label>
   <label className="block text-sm">{t('academic.parent')}<select name="parentId" defaultValue={record?.parentId??''} className="mt-1 w-full rounded-lg border border-line p-3"><option value="">{t('academic.noParent')}</option>{roots.map(link=><option key={link.milestoneId} value={link.milestoneId}>{data.commitments.find(task=>task.id===link.commitmentId)?.title}</option>)}</select></label>
   <p className="text-xs leading-relaxed text-soft">{t('academic.groupNote')}</p>
   <Button type="submit" variant="primary">{t(busy?'academic.saving':'academic.save')}</Button>
  </fieldset>
 </form>
}
