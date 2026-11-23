import { useState } from 'react'
import { useI18n } from '@/system/i18n/useI18n'
import { useReducedMotion } from '../hooks/useReducedMotion'

const spots = [
  { x: 6, y: 14, size: 58, delay: 0.1, tone: 'var(--tk-info)' },
  { x: 30, y: 38, size: 48, delay: 1.4, tone: 'var(--tk-clay-soft)' },
  { x: 54, y: 12, size: 62, delay: 0.7, tone: 'var(--tk-ink)' },
  { x: 78, y: 34, size: 50, delay: 2.1, tone: 'var(--tk-sage)' },
  { x: 14, y: 58, size: 52, delay: 1.1, tone: 'var(--tk-honey)' },
  { x: 40, y: 66, size: 44, delay: 2.6, tone: 'var(--tk-info)' },
  { x: 64, y: 58, size: 56, delay: 0.4, tone: 'var(--tk-clay-soft)' },
  { x: 88, y: 64, size: 42, delay: 1.7, tone: 'var(--tk-ink)' },
  { x: 22, y: 30, size: 38, delay: 2.3, tone: 'var(--tk-sage)' },
  { x: 48, y: 46, size: 36, delay: 0.9, tone: 'var(--tk-honey)' },
  { x: 72, y: 16, size: 40, delay: 1.9, tone: 'var(--tk-info)' },
  { x: 8, y: 78, size: 46, delay: 0.2, tone: 'var(--tk-clay-soft)' },
] as const

export function BubblePop({ onComplete }: { onComplete: () => void }) {
  const { t } = useI18n()
  const reduced = useReducedMotion()
  const [popped, setPopped] = useState<readonly number[]>([])
  const [round, setRound] = useState(0)
  const done = popped.length === spots.length

  const pop = (index: number) => {
    if (done || popped.includes(index)) return
    const next = [...popped, index]
    setPopped(next)
    if (next.length === spots.length) onComplete()
  }

  const restart = () => {
    setPopped([])
    setRound(value => value + 1)
  }

  return <div className="space-y-3">
    <p className="text-xs leading-relaxed text-soft">{t('cozy.bubblesInstructions')}</p>

    <div key={round} data-bubble-stage className="relative h-[21rem] overflow-hidden rounded-2xl bg-muted sm:h-[23rem]">
      <div aria-hidden="true" className="pointer-events-none absolute inset-x-0 bottom-0 h-24 bg-muted" />
      {spots.map((spot, index) => {
        const isPopped = popped.includes(index)
        return <button type="button" key={index} data-bubble={index} aria-pressed={isPopped} aria-label={t('cozy.bubble', { number: index + 1 })} disabled={isPopped}
          onClick={() => pop(index)}
          className={`cozy-focus absolute rounded-full border-2 border-white/35 shadow-sm transition-[filter] ${isPopped ? (reduced ? 'opacity-0' : 'cozy-popped') : reduced ? '' : 'cozy-float hover:brightness-110'}`}
          style={{
            left: `${spot.x}%`, top: `${spot.y}%`, width: spot.size, height: spot.size,
            animationDelay: isPopped ? '0s' : `${spot.delay}s`,
            background: `radial-gradient(circle at 32% 28%, var(--tk-surface), ${spot.tone} 38%, color-mix(in srgb,${spot.tone} 65%, transparent) 72%, transparent 100%)`,
          }}>
          <span aria-hidden="true" className="absolute left-[22%] top-[18%] h-1/4 w-1/4 rounded-full bg-white/60" />
        </button>
      })}
    </div>

    <div aria-live="polite" className="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-surface px-4 py-3">
      <p className="text-sm text-soft">{t('cozy.bubbleProgress', { count: popped.length })}</p>
      {done
        ? <div className="flex items-center gap-3"><span className="cozy-serif text-lg text-ink">{t('cozy.score', { score: popped.length })}</span><button type="button" onClick={restart} className="cozy-focus rounded-full bg-honey-soft px-4 py-2 text-xs font-semibold text-ink">{t('cozy.bubbleReset')}</button></div>
        : <button type="button" onClick={restart} className="cozy-focus rounded-full border border-line px-4 py-2 text-xs text-soft">{t('cozy.bubbleReset')}</button>}
    </div>
    {done && <p className="cozy-pop text-sm text-honey">{t('cozy.bubbleDone')}</p>}
  </div>
}
