import { useEffect, useState } from 'react'
import { useI18n } from '@/system/i18n/useI18n'
import type { MessageKey } from '@/system/i18n/messages'
import type { BreakLength, CozyActivity } from '../objects/CozyActivity'
import { breakLengths } from '../functions/activities'

type Phase = 'idle' | 'running' | 'paused' | 'done'

const plans: Record<BreakLength, { label: MessageKey; hint: MessageKey; activity?: CozyActivity }> = {
  30: { label: 'cozy.activityBreathe', hint: 'cozy.activityBreatheHint' },
  120: { label: 'cozy.activityRain', hint: 'cozy.activityRainHint' },
  300: { label: 'cozy.activityBreathing', hint: 'cozy.activityBreathingHint', activity: 'breathing' },
  600: { label: 'cozy.activityProper', hint: 'cozy.activityProperHint' },
}

function clock(seconds: number) {
  const safe = Math.max(0, seconds)
  const minutes = Math.floor(safe / 60)
  return `${minutes}:${String(safe % 60).padStart(2, '0')}`
}

export function LowEnergyChooser({ length, onLength, onActivity, onComplete }: {
  length: BreakLength
  onLength: (length: BreakLength) => void
  onActivity: (activity: CozyActivity) => void
  onComplete: (activity: MessageKey) => void
}) {
  const { t, language } = useI18n()
  const [phase, setPhase] = useState<Phase>('idle')
  const [remaining, setRemaining] = useState<number>(length)
  const plan = plans[length]

  useEffect(() => {
    setPhase('idle')
    setRemaining(length)
  }, [length])

  useEffect(() => {
    if (phase !== 'running') return
    const timer = window.setInterval(() => setRemaining(value => Math.max(0, value - 1)), 1000)
    return () => window.clearInterval(timer)
  }, [phase])

  useEffect(() => {
    if (phase === 'running' && remaining === 0) {
      setPhase('done')
      onComplete(plan.label)
    }
  }, [phase, remaining, plan.label, onComplete])

  const ring = 2 * Math.PI * 54
  const progress = length > 0 ? remaining / length : 0

  return <section aria-labelledby="cozy-low-heading" className="cozy-panel rounded-2xl p-5 sm:p-7">
    <div className="flex flex-wrap items-start justify-between gap-4">
      <div className="max-w-md">
        <p className="text-[11px] font-semibold uppercase tracking-[.18em] text-clay">{language==='zh'?'低能量时刻':'Low-energy'}</p>
        <h2 id="cozy-low-heading" className="cozy-serif mt-1 text-2xl text-ink">{t('cozy.lowEnergy')}</h2>
        <p className="mt-2 text-sm leading-relaxed text-soft">{t('cozy.lowCardIntro')}</p>
      </div>
      <div className="flex flex-wrap gap-2">
        {breakLengths.map(value => <button key={value} type="button" data-cozy-break={value} aria-pressed={length === value}
          onClick={() => onLength(value)} className={`cozy-focus cozy-pill ${length === value ? 'cozy-pill-active' : ''}`}>{t(`cozy.time${value}`)}</button>)}
      </div>
    </div>

    <div className="mt-6 grid gap-5 md:grid-cols-[auto_1fr] md:items-center">
      <div className="relative mx-auto h-36 w-36 shrink-0">
        <svg viewBox="0 0 128 128" className="h-full w-full" aria-hidden="true">
          <circle cx="64" cy="64" r="54" fill="none" stroke="var(--tk-line)" strokeWidth="5" />
          <circle cx="64" cy="64" r="54" fill="none" stroke="var(--tk-clay)" strokeWidth="5" strokeLinecap="round"
            strokeDasharray={ring} strokeDashoffset={ring * (1 - progress)} transform="rotate(-90 64 64)" />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="cozy-serif text-3xl text-ink">{phase === 'done' ? '✓' : clock(remaining)}</span>
          {phase !== 'done' && <span className="mt-1 text-[10px] uppercase tracking-[.16em] text-soft">{t('cozy.timeLeft', { time: t(`cozy.time${length}`) })}</span>}
        </div>
      </div>

      <div className="min-w-0 space-y-4">
        {phase === 'done' ? <div className="cozy-pop space-y-1">
          <p className="cozy-serif text-xl text-ink">{t('cozy.breakDoneTitle')}</p>
          <p className="text-sm leading-relaxed text-soft">{t('cozy.breakDoneText', { duration: t(`cozy.time${length}`) })}</p>
        </div> : <div className="space-y-1">
          <p className="cozy-serif text-xl text-ink">{t(plan.label)}</p>
          <p className="text-sm leading-relaxed text-soft">{t(plan.hint)}</p>
        </div>}

        <div className="flex flex-wrap gap-2">
          {phase === 'done'
            ? <button type="button" onClick={() => { setPhase('idle'); setRemaining(length) }} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent transition hover:bg-clay">{t('cozy.breakAgain')}</button>
            : phase === 'idle'
              ? <button type="button" onClick={() => setPhase('running')} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent transition hover:bg-clay">{t('cozy.start')}</button>
              : <button type="button" onClick={() => setPhase(phase === 'running' ? 'paused' : 'running')} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent transition hover:bg-clay">{t(phase === 'running' ? 'cozy.pause' : 'cozy.resume')}</button>}
          {phase !== 'idle' && phase !== 'done' && <button type="button" onClick={() => { setPhase('done'); onComplete(plan.label) }}
            className="cozy-focus rounded-full border border-line px-4 py-2 text-sm text-ink transition hover:bg-surface">{t('cozy.breakFinish')}</button>}
          {plan.activity && phase !== 'running' && <button type="button" onClick={() => onActivity(plan.activity!)}
            className="cozy-focus rounded-full border border-line px-4 py-2 text-sm text-ink transition hover:bg-surface">→ {t(`cozy.${plan.activity}`)}</button>}
        </div>
      </div>
    </div>
  </section>
}
