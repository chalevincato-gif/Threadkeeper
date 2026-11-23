import { useCallback, useEffect, useRef, useState } from 'react'
import { ListPersonalRewardsAPI } from '@/apis/rewards/ListPersonalRewardsAPI'
import type { RewardMilestoneView } from '@/objects/rewards/RewardMilestoneView'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'

type State = { readonly kind: 'loading' } | { readonly kind: 'ready'; readonly reward: RewardMilestoneView | null } | { readonly kind: 'error' }
/** Read existing earned facts only. Cozy never completes tasks or writes/reconciles achievements. */
function findEarned(after: RewardMilestoneId | null = null): Promise<RewardMilestoneView | null> {
  return new ListPersonalRewardsAPI(after, 50).send().then(page => {
    const earned = page.rewards.find(reward => reward.completionEventId && reward.achievedAt &&
      (reward.progress === 'unlocked' || reward.progress === 'claimed'))
    return earned ?? (page.nextCursor ? findEarned(page.nextCursor) : null)
  })
}
export function useCompanionReward() {
  const [state, setState] = useState<State>({ kind: 'loading' })
  const generation = useRef(0)
  const refresh = useCallback(() => {
    const ticket = ++generation.current
    return findEarned().then(reward => {
      if (generation.current === ticket) setState({ kind: 'ready', reward })
    }, () => { if (generation.current === ticket) setState({ kind: 'error' }) })
  }, [])
  useEffect(() => {
    void refresh()
    const focus = () => { void refresh() }
    const events=['focus','threadkeeper-tasks','threadkeeper-rewards']
    events.forEach(event=>window.addEventListener(event,focus))
    return () => { generation.current += 1; events.forEach(event=>window.removeEventListener(event,focus)) }
  }, [refresh])
  return { state, refresh }
}
