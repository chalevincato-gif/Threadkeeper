import { memoryPictures } from '../objects/MemoryBoard'
import type { MemoryBoard } from '../objects/MemoryBoard'

/** Entropy is injected at the UI boundary; the game rules are deterministic and immutable. */
export function createMemoryBoard(entropy: readonly number[]): MemoryBoard {
  return {
    cards: Array.from({ length: 12 }, (_, id) => ({ id, picture: memoryPictures[id % memoryPictures.length] }))
      .toSorted((a, b) => (entropy[a.id] ?? a.id) - (entropy[b.id] ?? b.id) || a.id - b.id),
    open: [],
    matched: [],
  }
}
export function revealCard(board: MemoryBoard, id: number): MemoryBoard {
  const card = board.cards.find(item => item.id === id)
  if (!card || board.open.length === 2 || board.open.includes(id) || board.matched.includes(card.picture)) return board
  const open = [...board.open, id]
  const pair = open.length === 2 && board.cards.find(item => item.id === open[0])?.picture === card.picture
  return pair ? { ...board, open: [], matched: [...board.matched, card.picture] } : { ...board, open }
}
export function turnBack(board: MemoryBoard): MemoryBoard {
  return board.open.length === 2 ? { ...board, open: [] } : board
}
