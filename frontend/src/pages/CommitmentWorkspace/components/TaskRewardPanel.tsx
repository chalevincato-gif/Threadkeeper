import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Modal } from '@/components/ui/Modal'
import { Notice } from '@/components/ui/Notice'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import { toRewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
import { CreateTaskRewardAPI } from '@/apis/rewards/CreateTaskRewardAPI'
import { RewardCard } from '@/features/rewards/components/RewardCard'
import { RewardForm } from '@/features/rewards/components/RewardForm'
import { useRewardMutation } from '@/features/rewards/hooks/useRewardMutation'
import { useTaskReward } from '../hooks/useTaskReward'

export function TaskRewardPanel({ commitment }: { commitment: CommitmentRecord }) {
  const { t } = useI18n()
  const { state, reload } = useTaskReward(commitment.id, commitment.updatedAt)
  const mutation = useRewardMutation(reload)
  const [creating, setCreating] = useState(false)
  const reward = state.kind === 'ready' ? state.reward : null
  const eligible = ['active', 'waiting', 'blocked'].includes(commitment.status)
  return <section aria-label={t('rewards.title')} className="space-y-3">
    <div className="flex flex-wrap items-center justify-between gap-2"><h2 className="text-lg font-semibold">{t('rewards.title')}</h2>
      <Link to="/rewards" className="text-sm text-clay underline">{t('rewards.open')}</Link></div>
    {state.kind === 'loading' ? <p role="status" className="text-sm text-soft">{t('rewards.loading')}</p> :
      state.kind === 'error' ? <Notice tone="error">{state.issue}</Notice> :
      reward ? <RewardCard reward={reward} onChanged={reload} allowEdit /> :
      <div className="rounded-xl bg-muted/50 p-4"><p className="mb-3 text-sm text-soft">{t(eligible ? 'rewards.setup' : 'rewards.notEligible')}</p>
        {eligible && <Button onClick={() => setCreating(true)}>{t('rewards.add')}</Button>}</div>}
    {state.kind !== 'loading' && (state.kind === 'error' || state.issue) && <>
      {state.kind === 'ready' && <Notice tone="error">{state.issue}</Notice>}
      <Button onClick={() => void reload()}>{t('rewards.retry')}</Button>
    </>}
    {mutation.state.message && <Notice tone="error">{mutation.state.message}</Notice>}
    {mutation.uncertain && <Button onClick={mutation.retry}>{t('rewards.retryOriginal')}</Button>}
    {creating && !reward && <Modal title={t('rewards.add')} onClose={() => { if (!mutation.busy && !mutation.uncertain) setCreating(false) }}>
      <RewardForm disabled={mutation.busy || mutation.uncertain} onSave={values => {
        const request = new CreateTaskRewardAPI(toRewardMilestoneId(crypto.randomUUID()), commitment.id, values.map(description => ({ description })))
        void mutation.run(() => request.send()).then(ok => { if (ok) setCreating(false) })
      }} />
      {mutation.state.message && <p role="alert" className="mt-3 text-sm text-danger">{mutation.state.message}</p>}
      {mutation.uncertain && <Button onClick={mutation.retry}>{t('rewards.retryOriginal')}</Button>}
    </Modal>}
  </section>
}
