import { useI18n } from '@/system/i18n/useI18n'
import type { CozyActivity } from '../objects/CozyActivity'
import { BubblePop } from './BubblePop'
import { BreathingFlower } from './BreathingFlower'
import { MemoryMatch } from './MemoryMatch'
import { CozySymbol } from './CozySymbol'
import {ZenGarden} from './ZenGarden'
import {RipplePond} from './RipplePond'
import {useVisibleAnimation} from '../hooks/useVisibleAnimation'

const activities: readonly CozyActivity[] = ['zen','bubbles','ripples','breathing','memory']

const tints: Record<CozyActivity, { background: string; accent: string; art: string }> = {
  zen:{background:'var(--tk-honey-soft)',accent:'var(--tk-honey)',art:'leaf'},
  ripples:{background:'var(--tk-info-soft)',accent:'var(--tk-info)',art:'bubbles'},
  bubbles: { background: 'var(--tk-info-soft)', accent: 'var(--tk-info)', art: 'bubbles' },
  breathing: { background: 'var(--tk-sage-soft)', accent: 'var(--tk-sage)', art: 'flower' },
  memory: { background: 'var(--tk-clay-soft)', accent: 'var(--tk-clay)', art: 'cards' },
}

function CardArt({ kind, accent }: { kind: string; accent: string }) {
  if (kind === 'bubbles') return <svg viewBox="0 0 64 64" className="h-14 w-14" aria-hidden="true" fill="none" stroke={accent} strokeWidth="2">
    <circle cx="22" cy="26" r="12" /><circle cx="44" cy="18" r="8" /><circle cx="42" cy="42" r="10" />
    <path d="M17 21c2-2 5-3 8-2M21 47c1 1 3 2 4 2" strokeLinecap="round" opacity="0.7" />
  </svg>
  if (kind === 'flower') return <CozySymbol picture="flower" className="h-14 w-14" />
  return <svg viewBox="0 0 64 64" className="h-14 w-14" aria-hidden="true" fill="none" stroke={accent} strokeWidth="2">
    <rect x="8" y="14" width="22" height="30" rx="3" transform="rotate(-8 8 14)" /><rect x="34" y="16" width="22" height="30" rx="3" transform="rotate(6 34 16)" />
    <path d="M18 24h8m-8 6h8m14 0h8m-8 6h8" strokeLinecap="round" opacity="0.65" />
  </svg>
}

export function ActivityShelf({ selected, onSelect, onComplete }: {
  selected: CozyActivity
  onSelect: (activity: CozyActivity) => void
  onComplete: (activity: CozyActivity) => void
}) {
  const { t } = useI18n()
  const animation=useVisibleAnimation<HTMLElement>()
  return <section ref={animation} id="cozy-activities" aria-labelledby="cozy-games-heading" className="min-w-0 scroll-mt-6 space-y-4">
    <header className="min-w-0 flex flex-wrap items-end justify-between gap-3">
      <div className="min-w-0">
        <h2 id="cozy-games-heading" className="cozy-serif text-2xl text-ink">{t('cozy.gamesTitle')}</h2>
        <p className="mt-1 text-sm text-soft">{t('cozy.gamesIntro')}</p>
      </div>
    </header>

    <div role="group" aria-label={t('cozy.gamesTitle')} className="flex gap-2 overflow-x-auto pb-2">
      {activities.map(activity => {
        const tint = tints[activity]
        return <button type="button" key={activity} aria-pressed={selected === activity} aria-controls="cozy-game"
          data-activity={activity} onClick={() => onSelect(activity)}
          className="cozy-focus group relative min-w-36 flex-1 overflow-hidden rounded-xl px-4 py-3 text-left transition duration-200"
          style={{ backgroundColor: tint.background, boxShadow: selected === activity ? `inset 0 0 0 2px ${tint.accent}` : 'inset 0 0 0 1px var(--tk-line)' }}>
          <div aria-hidden="true" className="pointer-events-none absolute -right-4 -top-6 h-20 w-20 rounded-full opacity-20" style={{ backgroundColor: tint.accent }} />
          <div className="relative flex items-start justify-between gap-2">
            <div className="min-w-0">
              <h3 className="cozy-serif text-lg text-ink">{t(`cozy.${activity}`)}</h3>
            </div>
            <div className="hidden shrink-0 opacity-90 xl:block"><CardArt kind={tint.art} accent={tint.accent} /></div>
          </div>
          <span className="relative mt-4 inline-flex items-center gap-2 rounded-full px-3 py-1.5 text-xs font-semibold" style={{ backgroundColor: tint.accent, color: 'var(--tk-on-accent)' }}>
            {t('cozy.play')} <span aria-hidden="true">→</span>
          </span>
        </button>
      })}
    </div>

    <div id="cozy-game" role="region" aria-label={t(`cozy.${selected}`)} className="cozy-panel rounded-2xl p-4 sm:p-6">
      <div className="mb-3 flex items-center justify-between gap-3">
        <h3 className="cozy-serif text-xl text-ink">{t(`cozy.${selected}`)}</h3>
        <span className="rounded-full border border-line px-3 py-1 text-[11px] text-soft">{t('cozy.play')}</span>
      </div>
      {selected === 'bubbles' && <BubblePop onComplete={() => onComplete(selected)} />}
      {selected === 'breathing' && <BreathingFlower onComplete={() => onComplete(selected)} />}
      {selected === 'memory' && <MemoryMatch onComplete={() => onComplete(selected)} />}
      {selected === 'zen' && <ZenGarden/>}
      {selected === 'ripples' && <RipplePond/>}
    </div>
  </section>
}
