import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { RewardCard } from '@/features/rewards/components/RewardCard'
import { useI18n } from '@/system/i18n/useI18n'
import { usePersonalRewards } from './hooks/usePersonalRewards'

export default function Rewards() {
  const { t, language } = useI18n()
  const page = usePersonalRewards()
  const rewards = page.state.kind === 'ready' ? page.state.rewards : []
  const active = rewards.filter(reward => !reward.archivedAt && reward.progress !== 'claimed')
  const history = rewards.filter(reward => reward.archivedAt || reward.progress === 'claimed')
  return <div className="space-y-7">
    <header className="border-b border-line/70 pb-5"><p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language === 'zh' ? '小小奖励' : 'Little rewards'}</p><h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('rewards.title')}</h1><p className="mt-2 max-w-2xl text-sm leading-relaxed text-soft">{t('rewards.intro')}</p></header>
    {page.state.kind === 'loading' && <p role="status">{t('rewards.loading')}</p>}
    {page.state.kind !== 'loading' && (page.state.kind === 'error' || page.state.issue) && <div className="space-y-3">
      <Notice tone="error">{page.state.issue}</Notice><Button disabled={page.checking} onClick={() => void page.reload()}>{t('rewards.retry')}</Button></div>}
    {page.state.kind === 'ready' && (!rewards.length ? <div className="rounded-2xl border border-dashed border-line bg-surface px-6 py-12 text-center">
      <Mascot className="mx-auto h-16 w-16" /><p className="mt-4 text-sm text-soft">{t('rewards.empty')}</p><Link to="/commitments" className="mt-3 inline-block text-sm text-clay underline underline-offset-4">{t('nav.commitments')}</Link>
    </div> : <>
      <section aria-label={t('rewards.active')} className="space-y-3"><h2 className="font-display text-xl">{t('rewards.active')} <span className="ml-1 rounded-full bg-muted px-2 py-0.5 align-middle text-xs text-soft">{active.length}</span></h2>
        {active.length === 0 ? <p className="rounded-2xl border border-dashed border-line bg-surface px-5 py-6 text-sm text-soft">{t('rewards.noHistory')}</p> : <div className="grid gap-4 lg:grid-cols-2">{active.map(reward => <RewardCard key={reward.milestoneId} reward={reward} onChanged={page.reload} />)}</div>}
      </section>
      <section aria-label={t('rewards.history')} className="space-y-3"><h2 className="font-display text-xl">{t('rewards.history')}</h2>
        {!history.length && <p className="text-sm text-soft">{t('rewards.noHistory')}</p>}
        <div className="grid gap-4 lg:grid-cols-2">{history.map(reward => <RewardCard key={reward.milestoneId} reward={reward} onChanged={page.reload} />)}</div>
      </section>
      <p className="text-xs text-soft">{t('rewards.pageHint')}</p>
      {page.state.nextCursor && <Button disabled={page.checking} onClick={page.more}>{page.checking ? t('rewards.loading') : t('rewards.more')}</Button>}
    </>)}
  </div>
}
