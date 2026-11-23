import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { useI18n } from '@/system/i18n/useI18n'
import type { Priority } from '@/objects/commitments/Priority'
import type { CommitmentEditForm } from '@/pages/CommitmentWorkspace/objects/CommitmentEditForm'

const fieldClass =
  'w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20'
const labelClass = 'mb-1 block text-sm font-medium text-ink'

export function EditPanel({
  editForm,
  onFormChange,
  onSave,
}: {
  editForm: CommitmentEditForm
  onFormChange: (form: CommitmentEditForm) => void
  onSave: () => void
}) {
  const { t } = useI18n()
  return (
    <Card>
      <h2 className="font-display text-lg text-ink">{t('workspace.edit.title')}</h2>
      <label className={labelClass} htmlFor="edit-estimate">{t('estimate.label')}</label>
      <input id="edit-estimate" type="number" min={1} max={10080} step={1} value={editForm.estimatedMinutes} onChange={event => onFormChange({ ...editForm, estimatedMinutes: event.target.value })} className={fieldClass} />
      <div className="mt-3 grid gap-4 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <label className={labelClass}>{t('workspace.edit.titleLabel')}</label>
          <input
            maxLength={200}
            value={editForm.title}
            onChange={(event) => onFormChange({ ...editForm, title: event.target.value })}
            className={fieldClass}
          />
        </div>
        <div>
          <label className={labelClass}>{t('workspace.edit.areaLabel')}</label>
          <input
            maxLength={80}
            value={editForm.area}
            onChange={(event) => onFormChange({ ...editForm, area: event.target.value })}
            className={fieldClass}
          />
        </div>
        <div>
          <label className={labelClass}>{t('workspace.edit.priorityLabel')}</label>
          <select
            value={editForm.priority}
            onChange={(event) => onFormChange({ ...editForm, priority: event.target.value as Priority })}
            className={fieldClass}
          >
            <option value="low">{t('priority.low')}</option>
            <option value="medium">{t('priority.medium')}</option>
            <option value="high">{t('priority.high')}</option>
          </select>
        </div>
        <div>
          <label className={labelClass}>{t('workspace.edit.deadlineLabel')}</label>
          <input
            type="date"
            value={editForm.deadline}
            onChange={(event) => onFormChange({ ...editForm, deadline: event.target.value })}
            className={fieldClass}
          />
        </div>
        <div>
          <label className={labelClass}>{t('workspace.edit.nextActionDateLabel')}</label>
          <input
            type="date"
            value={editForm.nextActionDate}
            onChange={(event) => onFormChange({ ...editForm, nextActionDate: event.target.value })}
            className={fieldClass}
          />
        </div>
        <div className="sm:col-span-2">
          <label className={labelClass}>{t('workspace.edit.nextActionLabel')}</label>
          <input
            value={editForm.nextAction}
            onChange={(event) => onFormChange({ ...editForm, nextAction: event.target.value })}
            placeholder={t('workspace.edit.nextActionPlaceholder')}
            className={fieldClass}
          />
        </div>
        <div className="sm:col-span-2">
          <label className={labelClass}>{t('workspace.edit.consequenceLabel')}</label>
          <input
            value={editForm.consequenceOfDelay}
            onChange={(event) => onFormChange({ ...editForm, consequenceOfDelay: event.target.value })}
            className={fieldClass}
          />
        </div>
        <div className="sm:col-span-2">
          <label className={labelClass}>{t('workspace.edit.descriptionLabel')}</label>
          <textarea
            value={editForm.description}
            onChange={(event) => onFormChange({ ...editForm, description: event.target.value })}
            rows={3}
            className={fieldClass}
          />
        </div>
      </div>
      <Button variant="primary" disabled={editForm.estimatedMinutes !== '' && (!Number.isInteger(Number(editForm.estimatedMinutes)) || Number(editForm.estimatedMinutes) < 1 || Number(editForm.estimatedMinutes) > 10080)} onClick={onSave} className="mt-4">
        {t('workspace.edit.save')}
      </Button>
    </Card>
  )
}
