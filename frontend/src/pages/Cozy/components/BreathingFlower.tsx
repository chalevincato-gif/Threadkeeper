import { useState,useEffect,useEffectEvent } from 'react'
import type { CSSProperties } from 'react'
import { useI18n } from '@/system/i18n/useI18n'
import { useBreathing } from '../hooks/useBreathing'
import { CozySymbol } from './CozySymbol'
import { useReducedMotion } from '../hooks/useReducedMotion'

export function BreathingFlower({ onComplete }: { onComplete: () => void }) {
  const { t } = useI18n()
  const breathing = useBreathing()
  const reduced=useReducedMotion()
  const [finished, setFinished] = useState(false)
  const [duration,setDuration]=useState(2)
  const { state, pace, phase } = breathing
  const cycle = pace === 'gentle' ? 10 : 12
  const inhaleSeconds = pace === 'gentle' ? 4 : 5
  const position = state.elapsedMs % (cycle * 1000)
  const phaseEnd = phase.phase === 'in' ? inhaleSeconds * 1000 : cycle * 1000
  const secondsLeft = Math.max(1, Math.ceil((phaseEnd - position) / 1000))

  const finish = () => {
    breathing.reset()
    setFinished(true)
    onComplete()
  }

  const start = () => {
    setFinished(false)
    breathing.reset()
    breathing.begin()
  }
  const completeInterval=useEffectEvent(()=>{breathing.reset();setFinished(true);onComplete()})
  useEffect(()=>{if(state.status==='running'&&state.elapsedMs>=duration*60000)completeInterval()},[state.elapsedMs,state.status,duration])

  return <div data-cozy-game="breathing" data-breath-status={state.status} className="grid gap-6 md:grid-cols-[minmax(0,260px)_1fr] md:items-center">
    <div className="relative mx-auto flex h-64 w-64 items-center justify-center">
      <div aria-hidden="true" className="absolute inset-4 rounded-full bg-honey-soft/50" />
      <div aria-hidden="true" className="absolute inset-0 rounded-full border border-line" />
      <div data-breath-flower className="flex h-44 w-44 items-center justify-center rounded-full"
        style={{ transform: reduced?undefined:`scale(${finished ? 1 : phase.scale})`, transition: reduced?'none':'transform 220ms linear', } as CSSProperties}>
        <CozySymbol picture="flower" className="h-40 w-40 shadow-sm" />
      </div>
      {!finished && state.status !== 'ready' && <span aria-hidden="true" className="absolute bottom-2 rounded-full bg-muted px-4 py-1 font-display text-2xl text-ink">{secondsLeft}</span>}
    </div>

    <div className="space-y-4">
      <p className="text-xs leading-relaxed text-soft">{t('cozy.breathingInstructions')}</p>
      <label className="block text-sm">{t('cozy.duration')}<select data-breath-duration value={duration} disabled={state.status==='running'} onChange={e=>{setDuration(Number(e.target.value));breathing.reset();setFinished(false)}} className="ml-3 rounded-lg border border-line px-3 py-2">{[1,2,3,5].map(value=><option key={value} value={value}>{value} {t('cozy.minutes')}</option>)}</select></label>

      {finished ? <div className="cozy-pop space-y-1">
        <p className="cozy-serif text-xl text-ink">{t('cozy.breathingDone')}</p>
        <p className="text-sm text-soft">{t('cozy.breathingHint')}</p>
      </div> : <div aria-live="polite" className="space-y-1">
        <p data-breath-phase={phase.phase} className="cozy-serif text-xl text-ink">
          {state.status === 'ready' ? t('cozy.breathReady') : state.status === 'paused' ? t('cozy.breathPaused') : t(phase.phase === 'in' ? 'cozy.breatheIn' : 'cozy.breatheOut')}
        </p>
        {state.status === 'running' && <p className="text-sm text-soft">{t('cozy.breathingSeconds', { seconds: secondsLeft })}</p>}
      </div>}

      <div className="flex flex-wrap gap-2">
        {state.status === 'ready' && <button type="button" onClick={start} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent">{t('cozy.start')}</button>}
        {state.status === 'running' && <button type="button" onClick={breathing.pause} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent">{t('cozy.pause')}</button>}
        {state.status === 'paused' && <button type="button" onClick={breathing.begin} className="cozy-focus rounded-full bg-clay px-4 py-2 text-sm font-semibold text-on-accent">{t('cozy.resume')}</button>}
        {state.status !== 'ready' && <button type="button" onClick={breathing.reset} className="cozy-focus rounded-full border border-line px-4 py-2 text-sm text-soft">{t('cozy.reset')}</button>}
        <button type="button" onClick={finish} className="cozy-focus rounded-full border border-line px-4 py-2 text-sm text-soft">{t('cozy.breakFinish')}</button>
      </div>

      <div>
        <p className="mb-2 text-[11px] uppercase tracking-[.16em] text-soft">{t('cozy.pace')}</p>
        <div className="flex flex-wrap gap-2">
          {(['gentle', 'slow'] as const).map(value => <button key={value} type="button" data-breath-pace={value} aria-pressed={pace === value}
            onClick={() => { setFinished(false); breathing.changePace(value) }}
            className={`cozy-focus rounded-full px-3 py-1.5 text-xs ${pace === value ? 'bg-honey-soft font-semibold text-ink' : 'border border-line text-soft'}`}>
            {t(value === 'gentle' ? 'cozy.paceGentle' : 'cozy.paceSlow')}
          </button>)}
        </div>
      </div>
    </div>
  </div>
}
