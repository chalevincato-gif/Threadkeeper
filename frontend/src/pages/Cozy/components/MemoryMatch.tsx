import { useEffect, useState } from 'react'
import { useI18n } from '@/system/i18n/useI18n'
import { createMemoryBoard, revealCard, turnBack } from '../functions/memory'
import type { MemoryBoard } from '../objects/MemoryBoard'
import { CozySymbol } from './CozySymbol'

const entropy = () => Array.from({ length: 12 }, () => Math.random())

function formatClock(ms: number) {
  const total = Math.floor(ms / 1000)
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`
}

export function MemoryMatch({ onComplete }: { onComplete: () => void }) {
  const { t } = useI18n()
  const [board, setBoard] = useState<MemoryBoard>(() => createMemoryBoard(entropy()))
  const [moves, setMoves] = useState(0)
  const [startedAt, setStartedAt] = useState<number | null>(null)
  const [elapsed, setElapsed] = useState(0)
  const done = board.matched.length === 6

  useEffect(() => {
    if (startedAt === null || done) return
    const timer = window.setInterval(() => setElapsed(Date.now() - startedAt), 250)
    return () => window.clearInterval(timer)
  }, [startedAt, done])

  const choose = (id: number) => {
    if (done || board.open.length === 2 || board.open.includes(id)) return
    const card = board.cards.find(item => item.id === id)
    if (!card || board.matched.includes(card.picture)) return
    const next = revealCard(board, id)
    if (next === board) return
    if (startedAt === null) setStartedAt(Date.now())
    setMoves(value => value + 1)
    setBoard(next)
    if (next.matched.length === 6) { setElapsed(Date.now() - (startedAt ?? Date.now())); onComplete() }
  }

  const restart = () => {
    setBoard(createMemoryBoard(entropy()))
    setMoves(0)
    setStartedAt(null)
    setElapsed(0)
  }

  return <div className="space-y-4">
    <p className="text-xs leading-relaxed text-soft">{t('cozy.memoryInstructions')}</p>

    <div className="flex flex-wrap items-center gap-x-5 gap-y-2 text-xs text-soft">
      <span data-memory-pairs>{t('cozy.memoryPair', { count: board.matched.length })}</span>
      <span data-memory-moves>{t('cozy.moves', { count: moves })}</span>
      <span data-memory-time>{t('cozy.elapsed', { time: formatClock(elapsed) })}</span>
      <button type="button" onClick={restart} className="cozy-focus ml-auto rounded-full border border-line px-3 py-2 text-xs text-ink">{t('cozy.memoryReset')}</button>
    </div>

    <div className="grid grid-cols-4 gap-2 rounded-2xl bg-muted p-3 sm:gap-3 sm:p-4">
      {board.cards.map(card => {
        const matched = board.matched.includes(card.picture)
        const open = board.open.includes(card.id)
        const visible = matched || open
        const pictureLabel = t(`cozy.${card.picture}`)
        return <button type="button" key={card.id} data-memory-card={card.id} aria-pressed={visible} onClick={() => choose(card.id)} disabled={visible}
          aria-label={visible ? t(matched ? 'cozy.cardMatched' : 'cozy.cardOpen', { number: card.id + 1, picture: pictureLabel }) : t('cozy.cardHidden', { number: card.id + 1 })}
          className={`cozy-focus relative aspect-square rounded-xl transition duration-200 ${visible ? 'bg-surface shadow-sm' : 'bg-muted hover:-translate-y-0.5 hover:brightness-105'} ${matched ? 'ring-2 ring-honey' : ''}`}>
          {visible
            ? <span className={`flex h-full w-full items-center justify-center ${matched ? 'cozy-pop' : ''}`}><CozySymbol picture={card.picture} className="h-[62%] w-[62%] text-ink" /></span>
            : <span aria-hidden="true" className="absolute inset-0 flex flex-col items-center justify-center gap-1 text-ink">
                <span className="text-lg">✦</span>
                <span className="h-px w-6 bg-clay" />
              </span>}
        </button>
      })}
    </div>

    {board.open.length === 2 && <button type="button" onClick={() => setBoard(turnBack(board))}
      className="cozy-focus rounded-full border border-line px-4 py-2 text-xs text-soft">{t('cozy.turnBack')}</button>}

    <div aria-live="polite" className="rounded-2xl bg-surface px-4 py-3">
      {done
        ? <div className="cozy-pop flex flex-wrap items-center justify-between gap-3">
            <div>
              <p className="cozy-serif text-lg text-ink">{t('cozy.memoryDoneTitle')}</p>
              <p className="mt-1 text-xs text-soft">{t('cozy.memoryTime', { time: formatClock(elapsed), moves })}</p>
            </div>
          </div>
        : <p className="text-sm text-soft">
            {board.open.length === 0 ? t('cozy.memoryReady') : board.open.length === 1 ? t('cozy.memoryOne') : t('cozy.memoryMismatch')}
          </p>}
    </div>
  </div>
}
