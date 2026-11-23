import { useCallback, useEffect, useRef, useState } from 'react'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import { GetTaskRewardAPI } from '@/apis/rewards/GetTaskRewardAPI'
import { ReconcileTaskRewardsAPI } from '@/apis/rewards/ReconcileTaskRewardsAPI'
import { useI18n } from '@/system/i18n/useI18n'

type State = { kind: 'loading' } | { kind: 'error'; issue: string } | { kind: 'ready'; reward: RewardMilestoneView | null; issue?: string }
export function useTaskReward(id: CommitmentId, updatedAt: string) {
  const { t } = useI18n()
  const [state, setState] = useState<State>({ kind: 'loading' })
  const generation = useRef(0)
  const reload = useCallback((): Promise<void> => {
    const ticket = ++generation.current
    return new GetTaskRewardAPI(id).send().then(async response => {
      const reward = response.reward
      if (reward && reward.progress === 'awaiting_completion' && !reward.archivedAt) {
        await new ReconcileTaskRewardsAPI([reward.milestoneId]).send()
        return new GetTaskRewardAPI(id).send()
      }
      return response
    }).then(response => { if (ticket === generation.current) setState({ kind: 'ready', reward: response.reward }) },
      () => { if (ticket === generation.current) setState(previous => previous.kind === 'ready' ?
        { ...previous, issue: t('rewards.loadError') } : { kind: 'error', issue: t('rewards.loadError') }) })
  }, [id, t])
  useEffect(() => {
    void reload()
    const focus = () => { void reload() }
    window.addEventListener('focus', focus)
    return () => { generation.current += 1; window.removeEventListener('focus', focus) }
  }, [reload, updatedAt])
  return { state, reload }
}
