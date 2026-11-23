export const memoryPictures = ['cat', 'book', 'cup', 'flower', 'leaf', 'star'] as const
export type MemoryPicture = typeof memoryPictures[number]
export type MemoryCard = { readonly id: number; readonly picture: MemoryPicture }
export type MemoryBoard = {
  readonly cards: readonly MemoryCard[]
  readonly open: readonly number[]
  readonly matched: readonly MemoryPicture[]
}
