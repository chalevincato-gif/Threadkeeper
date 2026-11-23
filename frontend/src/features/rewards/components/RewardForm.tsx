import { useId, useState } from 'react'
import { Button } from '@/components/ui/Button'
import { useI18n } from '@/system/i18n/useI18n'
import { validRewardChoices } from '../functions/validateChoices'

export function RewardForm({ initial = [''], disabled, onSave }: {
  initial?: readonly string[]; disabled: boolean; onSave: (choices: readonly string[]) => void
}) {
  const { t } = useI18n()
  const id = useId()
  const [values, setValues] = useState<readonly string[]>(initial)
  const [error, setError] = useState(false)
  const suggestions = ['movie', 'meal', 'shopping', 'evening', 'walk'] as const
  return <form onSubmit={event => { event.preventDefault(); if (!validRewardChoices(values)) { setError(true); return } setError(false); onSave(values.map(value => value.trim())) }} className="space-y-4">
    <p className="text-sm text-soft">{t('rewards.setup')}</p>
    <fieldset disabled={disabled} className="min-w-0 space-y-3">
      {values.map((value, index) => <div key={index}>
        <label htmlFor={id + index} className="block text-sm font-medium">{t('rewards.option', { number: index + 1 })}</label>
        <div className="mt-1 flex gap-2"><input id={id + index} data-reward-option={index} required maxLength={300} value={value}
          onChange={event => setValues(previous => previous.map((old, position) => position === index ? event.target.value : old))}
          className="min-w-0 flex-1 rounded-lg border border-line bg-surface px-3 py-2 text-ink" />
          {values.length > 1 && <Button type="button" size="sm" aria-label={t('rewards.remove', { number: index + 1 })}
            onClick={() => setValues(previous => previous.filter((_, position) => position !== index))}>×</Button>}</div>
      </div>)}
      {values.length < 3 && <Button type="button" onClick={() => setValues(previous => [...previous, ''])}>{t('rewards.another')}</Button>}
      <div><p className="mb-2 text-xs text-soft">{t('rewards.suggestions')}</p><div className="flex flex-wrap gap-2">
        {suggestions.map(key => <Button key={key} type="button" size="sm" variant="ghost" onClick={() => setValues(previous => {
          const blank = previous.findIndex(value => !value.trim())
          return previous.map((value, index) => index === (blank < 0 ? previous.length - 1 : blank) ? t(`rewards.${key}`) : value)
        })}>{t(`rewards.${key}`)}</Button>)}
      </div></div>
      {error && <p role="alert" className="text-sm text-danger">{t('rewards.invalid')}</p>}
      <Button type="submit" variant="primary">{disabled ? t('rewards.busy') : t('rewards.save')}</Button>
    </fieldset>
  </form>
}
