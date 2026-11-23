import { useState } from 'react'
import { Button } from '@/components/ui/Button'
import { SaveAcademicCourseAPI } from '@/apis/academics/SaveAcademicCourseAPI'
import { toAcademicCourseId } from '@/objects/academics/AcademicCourseId'
import type { AcademicCourseRecord } from '@/objects/academics/AcademicCourseRecord'
import type { SemesterId } from '@/objects/academics/SemesterId'
import { useI18n } from '@/system/i18n/useI18n'
export function CourseForm({semesterId,record,busy,onSave}:{semesterId:SemesterId;record?:AcademicCourseRecord;busy:boolean;onSave:(request:SaveAcademicCourseAPI)=>void}) {
 const {t}=useI18n()
 const [id]=useState(()=>record?.courseId??toAcademicCourseId(crypto.randomUUID()))
 return <form onSubmit={event=>{event.preventDefault();const data=new FormData(event.currentTarget);onSave(new SaveAcademicCourseAPI(id,semesterId,String(data.get('name')),String(data.get('code')),String(data.get('lecturer')),String(data.get('colour')) as AcademicCourseRecord['colour'],record?.version??null))}}>
  <fieldset disabled={busy} className="space-y-4">
   <label className="block text-sm">{t('academic.name')}<input name="name" required maxLength={120} defaultValue={record?.name} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
   <label className="block text-sm">{t('academic.code')}<input name="code" maxLength={30} defaultValue={record?.code} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
   <label className="block text-sm">{t('academic.lecturer')}<input name="lecturer" maxLength={120} defaultValue={record?.lecturer} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
   <label className="block text-sm">{t('academic.colour')}<select name="colour" defaultValue={record?.colour??'sage'} className="mt-1 w-full rounded-lg border border-line p-3">{(['sage','clay','info','honey'] as const).map(c=><option key={c} value={c}>{t(`academic.${c}`)}</option>)}</select></label>
   <Button type="submit" variant="primary">{t(busy?'academic.saving':'academic.save')}</Button>
  </fieldset>
 </form>
}
