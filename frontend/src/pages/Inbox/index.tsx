import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { CreateCommitmentAPI } from '@/apis/commitments/CreateCommitmentAPI'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import type { Priority } from '@/objects/commitments/Priority'

const emptyForm = {
  estimatedMinutes: '',
  title: '',
  area: '',
  priority: 'medium' as Priority,
  deadline: '',
  nextAction: '',
  consequenceOfDelay: '',
  description: '',
}

const fieldClass =
  'w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20'
const labelClass = 'mb-1 block text-sm font-medium text-ink'

export default function Inbox() {
  const { t, language } = useI18n()
  const [form, setForm] = useState(emptyForm)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const navigate = useNavigate()

  const update = (field: keyof typeof emptyForm, value: string) => {
    setForm((current) => ({ ...current, [field]: value }))
  }

  const submit = async (keepCapturing: boolean) => {
    if (form.estimatedMinutes !== '' && (!Number.isInteger(Number(form.estimatedMinutes)) || Number(form.estimatedMinutes) < 1 || Number(form.estimatedMinutes) > 10080)) {
      setError(t('estimate.invalid'))
      return
    }
    if (!form.title.trim()) {
      setError(t('inbox.errTitle'))
      return
    }
    setSubmitting(true)
    setError(null)
    setNotice(null)
    try {
      await sendAPI(
        new CreateCommitmentAPI({
          estimatedMinutes: form.estimatedMinutes === '' ? null : Number(form.estimatedMinutes),
          title: form.title,
          description: form.description,
          area: form.area,
          priority: form.priority,
          deadline: form.deadline || null,
          consequenceOfDelay: form.consequenceOfDelay,
          nextAction: form.nextAction,
          nextActionDate: null,
        }),
      )
      if (keepCapturing) {
        setForm(emptyForm)
        setNotice(t('inbox.noticeCaptured'))
      } else {
        navigate('/commitments')
      }
    } catch {
      setError(t('err.createCommitment'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="max-w-2xl space-y-6">
      <PageHeader title={t('inbox.title')} subtitle={t('inbox.subtitle')} />

      {error && <Notice tone="error">{error}</Notice>}
      {notice && <Notice tone="success">{notice}</Notice>}

      <Card>
        <div className="space-y-4">
          <div>
            <label className={labelClass} htmlFor="task-title">{language==='zh'?"要做什么？":"What do you need to do?"}</label>
            <input
              id="task-title"
              maxLength={200}
              value={form.title}
              onChange={(event) => update('title', event.target.value)}
              placeholder={t('inbox.titlePlaceholder')}
              className={fieldClass}
            />
          </div>
          <div><label className={labelClass} htmlFor="task-deadline">{t('inbox.deadlineLabel')}</label><input id="task-deadline" type="date" value={form.deadline} onChange={e=>update('deadline',e.target.value)} className={fieldClass}/></div>
          <div><label className={labelClass} htmlFor="task-priority">{t('inbox.priorityLabel')}</label><select id="task-priority" value={form.priority} onChange={e=>update('priority',e.target.value)} className={fieldClass}>{(['low','medium','high'] as const).map(p=><option key={p} value={p}>{t(`priority.${p}`)}</option>)}</select></div>
          <label className={labelClass} htmlFor="create-estimate">{t('estimate.label')}</label>
          <input id="create-estimate" type="number" min={1} max={10080} step={1} value={form.estimatedMinutes} onChange={event => update('estimatedMinutes', event.target.value)} className={fieldClass} />
          <details className="border-t border-line pt-4"><summary className="cursor-pointer text-sm font-medium text-soft">{language==='zh'?"更多选项":"More options"}</summary><div className="mt-4 space-y-4">{(['area','nextAction','consequenceOfDelay','description'] as const).map((key,i)=><label key={key} className="block text-sm">{t((['inbox.areaLabel','inbox.nextActionLabel','inbox.consequenceLabel','inbox.descriptionLabel'] as const)[i])}<input className={fieldClass} value={form[key]} maxLength={key==='area'?80:undefined} onChange={e=>update(key,e.target.value)}/></label>)}</div></details>
          <div className="flex flex-wrap gap-2.5 pt-1">
            <Button variant="primary" disabled={submitting} onClick={() => void submit(true)}>
              {t('inbox.captureAnother')}
            </Button>
            <Button disabled={submitting} onClick={() => void submit(false)}>
              {t('inbox.captureViewAll')}
            </Button>
          </div>
        </div>
      </Card>

    </div>
  )
}
