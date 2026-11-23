import type { useSchedule } from '../hooks/useSchedule'
import type { EventFormData } from '../objects/FormData'
import { useI18n } from '@/system/i18n/useI18n'
export function EventForm({page}:{page:ReturnType<typeof useSchedule>}) {
  const {t,language}=useI18n()
  const f=page.form
  const field=<K extends keyof EventFormData>(key:K,value:EventFormData[K])=>page.setForm(previous=>({...previous,[key]:value,...(key==='date' && previous.date===previous.endDate ? {endDate:String(value)} : {})}))
  const input=(key:'title'|'zoneId'|'date'|'endDate'|'start'|'end'|'validFrom'|'validUntil',type='text')=><label className="grid gap-1 text-sm">{t(`schedule.${key}`)}<input className="rounded-lg border border-line bg-surface p-2" type={type} value={f[key]} required={key!=='validUntil'} maxLength={key==='title'?200:undefined} onChange={e=>field(key,e.target.value)}/></label>
  return <form className="space-y-4" onSubmit={e=>{e.preventDefault();void page.save()}}>
    
    {page.selected && <p className="text-sm text-soft">{t('schedule.wholeRule')}</p>}
    {page.selected && 'Weekly' in page.selected.recurrence && <p className="text-sm text-soft">{language==='zh'?'修改重复规则或时区前，请先恢复所有单次例外。标题和类型仍可编辑。':'Restore all occurrence exceptions before changing recurrence or timezone. Title and kind can still be edited.'}</p>}
    <fieldset disabled={page.pending} className="grid gap-3 sm:grid-cols-2">
      {input('title')}<details className="sm:col-span-2"><summary className="cursor-pointer text-sm text-soft">{language==='zh'?"时区":"Timezone"} · {f.zoneId}</summary><div className="mt-2">{input('zoneId')}</div></details>
      <label>{t('schedule.kind')}<select className="block w-full rounded border border-line bg-surface p-2" value={f.kind} onChange={e=>field('kind',e.target.value as EventFormData['kind'])}>{(['class','work','appointment','personal'] as const).map(k=><option key={k} value={k}>{t(`schedule.${k}`)}</option>)}</select></label>
      <label>{t('schedule.recurrence')}<select className="block w-full rounded border border-line bg-surface p-2" value={f.mode} onChange={e=>field('mode',e.target.value as 'once'|'weekly')}><option value="once">{t('schedule.once')}</option><option value="weekly">{t('schedule.weekly')}</option></select></label>
      {f.mode==='once'?<>{input('date','date')}{!f.overnight && input('endDate','date')}</>:<><label>{t('schedule.weekday')}<select className="block border border-line bg-surface p-2" value={f.weekday} onChange={e=>field('weekday',Number(e.target.value))}>{Array.from({length:7},(_,i)=><option key={i} value={i+1}>{t(`schedule.day${i+1}` as 'schedule.day1')}</option>)}</select></label>{input('validFrom','date')}{input('validUntil','date')}</>}
      {input('start','time')}{input('end','time')}
      <label className="flex items-center gap-2"><input type="checkbox" checked={f.overnight} onChange={e=>field('overnight',e.target.checked)}/>{t('schedule.overnight')}</label>
    </fieldset>
    {page.error && <p role="alert" className="text-clay">{t(page.error.includes('SCHEDULE_NOT_FOUND')?'schedule.notFound':page.error.includes('SCHEDULE_')?'schedule.invalid':'schedule.failed')}</p>}
    <div className="flex gap-3"><button disabled={page.pending} className="rounded-lg bg-clay px-4 py-2 text-white">{t(page.pending?'schedule.saving':'schedule.save')}</button><button type="button" disabled={page.pending} onClick={page.reset}>{t('schedule.cancel')}</button></div>
  </form>
}
