import { useCallback, useEffect, useRef, useState } from 'react'
import { ListPersonalRewardsAPI, type ListPersonalRewardsResponse } from '@/apis/rewards/ListPersonalRewardsAPI'
import { ReconcileTaskRewardsAPI } from '@/apis/rewards/ReconcileTaskRewardsAPI'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import { useI18n } from '@/system/i18n/useI18n'

type State = { kind: 'loading' } | { kind: 'error'; issue: string } |
  { kind: 'ready'; rewards: RewardMilestoneView[]; nextCursor: RewardMilestoneId | null; issue?: string }
function fetchPages(count: number, cursor: RewardMilestoneId | null = null): Promise<ListPersonalRewardsResponse> {
  return new ListPersonalRewardsAPI(cursor, 50).send().then(async page => {
    const pending = page.rewards.filter(reward => reward.progress === 'awaiting_completion' && !reward.archivedAt).map(reward => reward.milestoneId)
    const current = pending.length ? await new ReconcileTaskRewardsAPI(pending).send().then(() => new ListPersonalRewardsAPI(cursor, 50).send()) : page
    if (count <= 1 || !current.nextCursor) return current
    const later = await fetchPages(count - 1, current.nextCursor)
    return { rewards: [...current.rewards, ...later.rewards], nextCursor: later.nextCursor }
  })
}
export function usePersonalRewards() {
  const { t } = useI18n()
  const [state, setState] = useState<State>({ kind: 'loading' })
  const [pageCount, setPageCount] = useState(1)
  const [checking, setChecking] = useState(false)
  const generation = useRef(0)
  const reload = useCallback((): Promise<void> => {
    const ticket = ++generation.current
    void Promise.resolve().then(() => { if (ticket === generation.current) setChecking(true) })
    return fetchPages(pageCount).then(page => {
      if (ticket === generation.current) setState({ kind: 'ready', ...page })
    }, () => {
      if (ticket === generation.current) setState(previous => previous.kind === 'ready' ?
        { ...previous, issue: t('rewards.loadError') } : { kind: 'error', issue: t('rewards.loadError') })
    }).finally(() => { if (ticket === generation.current) setChecking(false) })
  }, [pageCount, t])
  useEffect(() => {
    void reload()
    const focus = () => { void reload() }
    window.addEventListener('focus', focus)
    return () => { generation.current += 1; window.removeEventListener('focus', focus) }
  }, [reload])
  return { state, checking, reload, more: () => setPageCount(previous => previous + 1) }
}
