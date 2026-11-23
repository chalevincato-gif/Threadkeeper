import { useState } from 'react'
import { Button } from '@/components/ui/Button'
import { SaveSemesterAPI } from '@/apis/academics/SaveSemesterAPI'
import { toSemesterId } from '@/objects/academics/SemesterId'
import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
import { loadPlanningPreferences } from '@/system/time/WorkingWindow'
import { useI18n } from '@/system/i18n/useI18n'
export function SemesterForm({record,busy,onSave}:{record?:SemesterRecord;busy:boolean;onSave:(request:SaveSemesterAPI)=>void}) {
  const {t}=useI18n()
  const [id]=useState(()=>record?.semesterId??toSemesterId(crypto.randomUUID()))
  const [initialZone]=useState(()=>record?.zoneId??loadPlanningPreferences().zone)
  return <form onSubmit={event=>{event.preventDefault();const data=new FormData(event.currentTarget);onSave(new SaveSemesterAPI(id,String(data.get('name')),String(data.get('startDate')),String(data.get('endDate')),String(data.get('zoneId')),record?.version??null))}}>
    <fieldset disabled={busy} className="space-y-4">
      <label className="block text-sm">{t('academic.name')}<input name="name" required maxLength={120} defaultValue={record?.name} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
      <div className="grid grid-cols-2 gap-3">{(['startDate','endDate'] as const).map(key=><label key={key} className="min-w-0 text-sm">{t(key==='startDate'?'academic.start':'academic.end')}<input name={key} type="date" required defaultValue={record?.[key]} className="mt-1 w-full min-w-0 rounded-lg border border-line p-3"/></label>)}</div>
      <label className="block text-sm">{t('academic.zone')}<input name="zoneId" required defaultValue={initialZone} className="mt-1 w-full rounded-lg border border-line p-3"/></label>
      <Button type="submit" variant="primary">{t(busy?'academic.saving':'academic.save')}</Button>
    </fieldset>
  </form>
}
