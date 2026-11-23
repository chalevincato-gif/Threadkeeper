import { useState } from 'react'
import type { CSSProperties } from 'react'
import { useI18n } from '@/system/i18n/useI18n'
import type { MessageKey } from '@/system/i18n/messages'
import { CozySymbol } from './CozySymbol'

type Moment = {
  readonly title: MessageKey
  readonly text: MessageKey
  readonly picture: 'cup' | 'leaf' | 'star' | 'flower' | 'cat'
  readonly style: CSSProperties
  readonly rotation: string
  readonly tape: string
}

const moments: readonly Moment[] = [
  { title: 'cozy.momentTeaTitle', text: 'cozy.momentTeaText', picture: 'cup', rotation: '-2.5deg', tape: 'left-5',
    style: { backgroundColor: 'var(--tk-sage-soft)', color: 'var(--tk-ink)' } },
  { title: 'cozy.momentStretchTitle', text: 'cozy.momentStretchText', picture: 'leaf', rotation: '1.5deg', tape: 'right-6',
    style: { backgroundColor: 'var(--tk-surface)', color: 'var(--tk-ink)' } },
  { title: 'cozy.momentBetterTitle', text: 'cozy.momentBetterText', picture: 'star', rotation: '-1deg', tape: 'left-8',
    style: { backgroundColor: 'var(--tk-clay-soft)', color: 'var(--tk-ink)' } },
  { title: 'cozy.momentSlowTitle', text: 'cozy.momentSlowText', picture: 'flower', rotation: '2deg', tape: 'right-5',
    style: { backgroundColor: 'var(--tk-honey-soft)', color: 'var(--tk-ink)' } },
  { title: 'cozy.momentRestTitle', text: 'cozy.momentRestText', picture: 'cat', rotation: '-1.5deg', tape: 'left-7',
    style: { backgroundColor: 'var(--tk-clay-soft)', color: 'var(--tk-ink)' } },
]

export function SoftMoments() {
  const { t } = useI18n()
  const [offset, setOffset] = useState(0)
  const ordered = moments.map((_, index) => moments[(index + offset) % moments.length])

  return <section aria-labelledby="cozy-moments-heading" className="space-y-4">
    <header className="flex flex-wrap items-end justify-between gap-3">
      <div>
        <h2 id="cozy-moments-heading" className="cozy-serif text-2xl text-ink">{t('cozy.softMoments')}</h2>
        <p className="mt-1 text-sm text-soft">{t('cozy.softIntro')}</p>
      </div>
      <button type="button" data-cozy-shuffle onClick={() => setOffset(value => value + 1 + Math.floor(Math.random() * (moments.length - 1)) % moments.length)}
        className="cozy-focus rounded-full border border-line px-4 py-2 text-xs font-semibold text-ink transition hover:bg-surface">⟳ {t('cozy.shuffle')}</button>
    </header>

    <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-5 lg:gap-3">
      {ordered.map(moment => <article key={moment.title} data-postcard className="cozy-paper relative flex min-h-44 flex-col gap-2 rounded-sm px-4 pb-4 pt-6"
        style={{ ...moment.style, transform: `rotate(${moment.rotation})`, backgroundImage: 'none' }}>
        <span aria-hidden="true" className={`absolute top-1 ${moment.tape} h-3 w-12 -rotate-2 bg-surface shadow-sm`} />
        <CozySymbol picture={moment.picture} className="h-9 w-9 opacity-80" />
        <h3 className="cozy-serif text-base leading-snug">{t(moment.title)}</h3>
        <p className="text-xs leading-relaxed opacity-75">{t(moment.text)}</p>
      </article>)}
    </div>
  </section>
}
