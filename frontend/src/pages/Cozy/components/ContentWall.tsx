import { useState } from 'react'
import { Button } from '@/components/ui/Button'
import { useI18n } from '@/system/i18n/useI18n'
import { encouragements, nextNote, seasonForMonth } from '../functions/activities'
import { cozyArtwork, wallPictures } from '../objects/cozyContent'
import {useLocalClock} from '@/system/time/useLocalClock'
import {usePlanningPreferences} from '@/system/time/usePlanningPreferences'

export function ContentWall() {
  const { t } = useI18n()
  const {zone}=usePlanningPreferences(), clock=useLocalClock(zone)
  const season=seasonForMonth(clock?Number(clock.date.slice(5,7))-1:0)
  const [note, setNote] = useState(0)
  return <section id="cozy-wall" aria-labelledby="cozy-wall-heading" className="scroll-mt-6 space-y-5">
    <header><h2 id="cozy-wall-heading" className="font-display text-2xl">{t('cozy.wall')}</h2><p className="mt-2 text-sm text-soft">{t('cozy.wallIntro')}</p></header>
    <div className="grid items-start gap-5 sm:grid-cols-2 xl:grid-cols-3">
      {wallPictures.map(item => <article key={item.title} className="overflow-hidden rounded-2xl bg-surface">
        <img src={item.artwork.src} width={item.artwork.width} height={item.artwork.height} alt={t(item.artwork.alt)} loading="lazy" decoding="async" className="aspect-[8/5] h-auto w-full object-cover" />
        <div className="space-y-2 p-5"><h3 className="font-display text-xl">{t(item.title)}</h3><p className="text-sm leading-relaxed text-soft">{t(item.text)}</p></div>
      </article>)}
      <article className="space-y-4 rounded-2xl bg-clay-soft/60 p-6">
        <span aria-hidden="true" className="font-display text-5xl text-clay">“</span>
        <h3 className="text-xs font-semibold uppercase tracking-widest text-soft">{t('cozy.randomTitle')}</h3>
        <p role="status" className="min-h-24 font-display text-xl leading-relaxed">{t(encouragements[note])}</p>
        <Button onClick={() => setNote(previous => nextNote(previous, Math.random()))}>{t('cozy.another')}</Button>
      </article>
      <article className="overflow-hidden rounded-2xl bg-sage-soft/50">
        <img src={cozyArtwork.room.src} width={700} height={400} alt={t(cozyArtwork.room.alt)} loading="lazy" decoding="async" className="aspect-[8/5] h-auto w-full object-cover" />
        <div className="space-y-2 p-5"><h3 className="font-display text-xl">{t(`cozy.${season}`)}</h3><p className="text-sm leading-relaxed text-soft">{t(`cozy.${season}Text`)}</p><p className="text-xs text-soft">{t('cozy.seasonNote')}</p></div>
      </article>
    </div>
    <p className="rounded-2xl bg-muted/40 px-5 py-4 text-sm leading-relaxed text-soft">{t('cozy.offscreen')}</p>
    <p className="py-3 text-center text-xs leading-relaxed text-soft">{t('cozy.end')}</p>
  </section>
}
