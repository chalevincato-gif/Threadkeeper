import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { Modal } from '@/components/ui/Modal'
import { Notice } from '@/components/ui/Notice'
import { useI18n } from '@/system/i18n/useI18n'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardChoiceId } from '@/objects/rewards/RewardChoiceId'
import { toRewardClaimRequestId } from '@/objects/rewards/RewardClaimRequestId'
import { ClaimTaskRewardAPI } from '@/apis/rewards/ClaimTaskRewardAPI'
import { EditTaskRewardAPI } from '@/apis/rewards/EditTaskRewardAPI'
import { ArchiveTaskRewardAPI } from '@/apis/rewards/ArchiveTaskRewardAPI'
import { useRewardMutation } from '../hooks/useRewardMutation'
import { RewardForm } from './RewardForm'

export function RewardCard({ reward, onChanged, allowEdit = false }: { reward: RewardMilestoneView; onChanged: () => Promise<void>; allowEdit?: boolean }) {
  const { t, language } = useI18n()
  const mutation = useRewardMutation(onChanged)
  const [editing, setEditing] = useState(false)
  const [selection, setSelection] = useState<RewardChoiceId | ''>('')
  const selected = reward.choices.length === 1 ? reward.choices[0]?.choiceId : selection
  const chosen = reward.choices.find(choice => choice.choiceId === selected)
  const claimedChoice = reward.choices.find(choice => choice.choiceId === reward.claim?.choiceId)
  const unavailable = mutation.busy || mutation.uncertain
  return <article data-reward-id={reward.milestoneId} data-reward-progress={reward.progress} className="min-w-0 space-y-3 rounded-xl border border-line bg-surface p-4 sm:p-5">
    <div className="flex items-start gap-3">
      {reward.progress === 'unlocked' && <Mascot mood="happy" className="h-12 w-12 shrink-0" />}
      <div className="min-w-0"><h3 className="break-words font-semibold">{reward.taskTitle}</h3>
        <p role="status" className="mt-1 text-sm text-soft">{t(reward.progress === 'claimed' ? 'rewards.claimed' : reward.progress === 'unlocked' ? 'rewards.unlocked' : 'rewards.awaiting')}</p>
        {reward.archivedAt && <span className="text-xs text-soft">{t('rewards.archived')} · </span>}
        {reward.sourceDeleted && <span className="text-xs text-soft">{t('rewards.deleted')}</span>}
      </div>
    </div>
    {reward.progress === 'unlocked' ? <>
      <fieldset disabled={unavailable} className="min-w-0 space-y-2">
        <legend className="mb-2 text-sm font-medium">{t('rewards.choose')}</legend>
        {reward.choices.map(choice => <label key={choice.choiceId} className="flex cursor-pointer items-start gap-3 rounded-lg bg-muted/50 p-3 text-sm">
          <input type="radio" name={reward.milestoneId} value={choice.choiceId} checked={selected === choice.choiceId} onChange={() => setSelection(choice.choiceId)} className="mt-1" />
          <span className="min-w-0 break-words">{choice.description}</span>
        </label>)}
        <p className="text-xs text-soft">{t('rewards.meaning')}</p>
        <Button variant="success" disabled={!chosen} onClick={() => { if (chosen) {
          const request = new ClaimTaskRewardAPI(reward.milestoneId, chosen.choiceId, toRewardClaimRequestId(crypto.randomUUID()))
          void mutation.run(() => request.send())
        } }}>{t('rewards.claim')}</Button>
      </fieldset>
      <p className="text-xs text-soft">{t('rewards.evidence')} · {t('rewards.frozen')}</p>
    </> : reward.progress === 'claimed' ? <div className="rounded-lg bg-sage-soft p-3">
      <p className="break-words font-medium">{claimedChoice?.description}</p>
      <p className="mt-1 text-xs text-soft">{t('rewards.claimedAt', { date: reward.claim ? new Date(reward.claim.claimedAt).toLocaleString(language === 'zh' ? 'zh-CN' : 'en-GB') : '' })}</p>
    </div> : <ul className="space-y-1 text-sm text-soft">{reward.choices.map(choice => <li className="break-words" key={choice.choiceId}>· {choice.description}</li>)}</ul>}
    {reward.sourceDeleted && reward.progress === 'awaiting_completion' && <p className="text-xs text-soft">{t('rewards.sourceMissing')}</p>}
    <div className="flex flex-wrap gap-2">
      {reward.commitmentId && <Link to={`/commitments/${reward.commitmentId}`} className="rounded-lg px-2 py-1 text-sm text-clay underline">{t('rewards.task')}</Link>}
      {allowEdit && !reward.archivedAt && reward.progress === 'awaiting_completion' && <Button size="sm" disabled={unavailable} onClick={() => setEditing(true)}>{t('rewards.edit')}</Button>}
      {!reward.archivedAt && <Button size="sm" disabled={unavailable} onClick={() => { if (window.confirm(t('rewards.confirmArchive'))) void mutation.run(() => new ArchiveTaskRewardAPI(reward.milestoneId, reward.version).send()) }}>{t('rewards.archive')}</Button>}
    </div>
    {mutation.state.message && <Notice tone="error">{mutation.state.message}</Notice>}
    {mutation.uncertain && <Button onClick={mutation.retry}>{t('rewards.retryOriginal')}</Button>}
    {editing && <Modal title={t('rewards.edit')} onClose={() => { if (!unavailable) setEditing(false) }}>
      <RewardForm initial={reward.choices.map(choice => choice.description)} disabled={unavailable} onSave={values => {
        void mutation.run(() => new EditTaskRewardAPI(reward.milestoneId, reward.version, values.map(description => ({ description }))).send())
          .then(ok => { if (ok) setEditing(false) })
      }} />
      {mutation.state.message && <p role="alert" className="mt-3 text-sm text-danger">{mutation.state.message}</p>}
      {mutation.uncertain && <Button onClick={mutation.retry}>{t('rewards.retryOriginal')}</Button>}
    </Modal>}
  </article>
}
