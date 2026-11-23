import type { ScheduleEvent, ScheduleOccurrence } from '@/objects/schedule/ScheduleEvent'
import { Modal } from '@/components/ui/Modal'
import { Button } from '@/components/ui/Button'
import { useI18n } from '@/system/i18n/useI18n'
import type { useSchedule } from '../hooks/useSchedule'
import { OccurrenceActions } from './OccurrenceActions'

export function EventDetails({ page, event, occurrence, close }: { page: ReturnType<typeof useSchedule>; event: ScheduleEvent; occurrence: ScheduleOccurrence; close: () => void }) {
  const { t, language }=useI18n()
  const format=(instant:string)=>new Intl.DateTimeFormat(language==='zh'?'zh-CN':'en-GB',{timeZone:page.zone,dateStyle:'medium',timeStyle:'short'}).format(new Date(instant))
  return <Modal title={event.title} onClose={close}>
    <p className="mb-2 text-sm text-soft">{t(`schedule.${event.kind}`)} · {t('Weekly' in event.recurrence?'schedule.weekly':'schedule.once')}</p>
    <p className="font-medium">{format(occurrence.interval.start)} – {format(occurrence.interval.end)}</p>
    <p className="mt-1 text-xs text-soft">{page.zone}{event.zoneId!==page.zone && ` · ${language==='zh'?'活动时区':'Activity timezone'}: ${event.zoneId}`}</p>
    <div className="my-5 flex flex-wrap gap-2">
      <Button onClick={()=>{close();page.edit(event)}}>{language==='zh'?'Weekly' in event.recurrence?'编辑重复活动':'编辑活动':'Weekly' in event.recurrence?'Edit series':'Edit activity'}</Button>
      <Button variant="danger" disabled={page.pending} onClick={()=>void page.remove(event,t('schedule.confirm')).then(saved=>{if(saved)close()})}>{t('schedule.delete')}</Button>
    </div>
    <OccurrenceActions key={`${occurrence.originalDate}-${occurrence.interval.start}`} occurrence={occurrence} event={event} page={page}/>
    {page.error && <p role="alert" className="mt-3 text-danger">{language==='zh'?'无法保存，请检查时间后重试。':'Could not save. Check the times and try again.'}</p>}
  </Modal>
}
