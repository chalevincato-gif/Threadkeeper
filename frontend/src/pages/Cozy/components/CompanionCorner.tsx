import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { useI18n } from '@/system/i18n/useI18n'
import type { MessageKey } from '@/system/i18n/messages'
import { encouragements, greeting, nextNote } from '../functions/activities'
import { useCompanionReward } from '../hooks/useCompanionReward'
import { useReducedMotion } from '../hooks/useReducedMotion'
import { useLocalClock } from '@/system/time/useLocalClock'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'

type Interaction = 'greeting' | 'wave' | 'curious' | 'sleepy' | 'encourage' | 'attention' | 'celebrate' | 'nudge'
const moods = { greeting: 'calm', wave: 'happy', curious: 'curious', sleepy: 'sleepy', encourage: 'calm', attention: 'happy', celebrate: 'happy', nudge: 'sleepy' } as const

export type CompanionCelebration = { readonly activity: MessageKey; readonly id: number }

export function CompanionCorner({ idleAnimation, onAnimation, celebration, externalAttention = 0 }: {
  idleAnimation: boolean
  onAnimation: (value: boolean) => void
  celebration: CompanionCelebration | null
  externalAttention?: number
}) {
  const { t } = useI18n()
  const {zone}=usePlanningPreferences()
  const clock=useLocalClock(zone)
  const [interaction, setInteraction] = useState<Interaction>('greeting')
  const [note, setNote] = useState(0)
  const [attention, setAttention] = useState(0)
  const context = useCompanionReward()
  const reduced = useReducedMotion()
  const earned = context.state.kind === 'ready' ? context.state.reward : null

  const attentionRef = useRef(0)
  useEffect(() => {
    const hasNew = externalAttention > attentionRef.current
    attentionRef.current = externalAttention
    if (hasNew) setInteraction(externalAttention%4===1?'wave':externalAttention%4===2?'curious':externalAttention%4===3?'sleepy':'greeting')
  }, [externalAttention])

  useEffect(() => {
    if (!celebration) return
    setInteraction('celebrate')
  }, [celebration])

  const message: MessageKey =
    interaction === 'greeting' ? greeting(clock?.hour??12)
      : interaction === 'encourage' ? encouragements[note]
        : interaction === 'attention' ? 'cozy.attentionNote'
          : interaction === 'nudge' ? 'cozy.breakNudge'
            : interaction === 'celebrate' ? (celebration ? 'cozy.celebrateText' : earned ? 'cozy.achievement' : 'cozy.note0')
              : `cozy.${interaction}` as MessageKey

  const pet = () => {
    const visits = attention + 1
    setAttention(visits)
    setInteraction(visits % 4 === 0 ? 'nudge' : visits%4===1?'wave':visits%4===2?'curious':'sleepy')
  }

  return <aside id="cozy-companion" aria-label={t('cozy.companion')}
    className="cozy-paper relative flex h-full flex-col gap-4 overflow-hidden rounded-2xl px-5 py-6 sm:px-7">
    <div aria-hidden="true" className="pointer-events-none absolute -right-6 -top-6 h-24 w-24 rounded-full bg-clay-soft" />
    <div aria-hidden="true" className="pointer-events-none absolute -left-8 bottom-10 h-20 w-20 rounded-full bg-sage-soft" />
    <p className="relative text-[11px] font-semibold uppercase tracking-[.18em] text-clay">{t('cozy.companion')}</p>

    <div className="relative rounded-2xl rounded-tl-sm bg-surface px-4 py-3 shadow-sm">
      <p role="status" aria-live="polite" data-cozy-dialogue className="min-h-14 font-display text-base leading-relaxed text-ink">
        {t(message, { title: earned?.taskTitle ?? '', activity: celebration ? t(celebration.activity) : '' })}
      </p>
      <span aria-hidden="true" className="absolute -bottom-2 left-6 h-4 w-4 rotate-45 bg-surface" />
    </div>

    <div className="relative flex items-end gap-3">
      <button type="button" data-cozy-mascot data-mood={moods[interaction]} onClick={pet} aria-label={t('cozy.pet')}
        className={`cozy-focus shrink-0 rounded-full bg-surface p-1 shadow-inner transition hover:bg-surface ${idleAnimation && !reduced ? 'motion-safe:animate-pulse [animation-duration:6s]' : ''}`}>
        <Mascot mood={moods[interaction]} className="h-20 w-20" />
      </button>
      <div className="pb-1">
        <p className="text-xs leading-relaxed text-ink">{t('cozy.petHint')}</p>
        <div aria-hidden="true" className="mt-2 flex gap-1.5 text-clay">
          <span className="cozy-twinkle text-sm">♥</span>
          <span className="cozy-twinkle text-xs" style={{ animationDelay: '1s' }}>♥</span>
          <span className="cozy-twinkle text-[10px]" style={{ animationDelay: '1.8s' }}>♥</span>
        </div>
      </div>
    </div>

    <div className="relative mt-auto flex flex-wrap gap-2">
      <button type="button" onClick={() => { setNote(previous => nextNote(previous, Math.random())); setInteraction('encourage') }}
        className="cozy-focus rounded-full bg-clay px-4 py-2 text-xs font-semibold text-on-accent transition hover:opacity-90">{t('cozy.encourage')}</button>
      <button type="button" onClick={pet} className="cozy-focus rounded-full border border-line px-4 py-2 text-xs font-semibold text-ink transition hover:bg-muted">{t('cozy.attention')}</button>
      {(earned || celebration) && <button type="button" data-cozy-celebrate onClick={() => setInteraction('celebrate')}
        className="cozy-focus rounded-full border border-line px-4 py-2 text-xs font-semibold text-clay transition hover:bg-muted">{t('cozy.celebrate')}</button>}
    </div>

    {earned && <Link to="/rewards" className="relative inline-block text-xs font-medium text-clay underline underline-offset-4">{t('cozy.rewardLink')}</Link>}
    {context.state.kind === 'error' && <div className="relative text-xs leading-relaxed text-ink"><p>{t('cozy.rewardError')}</p><button type="button" className="mt-1 underline" onClick={() => void context.refresh()}>{t('cozy.retry')}</button></div>}

    <div className="relative border-t border-line pt-3">
      <label className="flex items-center gap-2 text-xs text-ink"><input type="checkbox" checked={idleAnimation} disabled={reduced} onChange={event => onAnimation(event.target.checked)} />{t('cozy.idle')}</label>
      {reduced && <p className="mt-1 text-[11px] leading-relaxed text-ink">{t('cozy.reduced')}</p>}
    </div>
  </aside>
}
