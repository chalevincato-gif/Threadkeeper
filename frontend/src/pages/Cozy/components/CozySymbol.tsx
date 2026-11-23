import type { MemoryPicture } from '../objects/MemoryBoard'

/** Original small line drawings, shared by the cards and breathing activity. */
export function CozySymbol({ picture, className = 'h-12 w-12' }: { picture: MemoryPicture; className?: string }) {
  return <svg viewBox="0 0 64 64" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" className={className}>
    {picture === 'cat' && <><path d="M14 29 12 12l16 9h8l16-9-2 17c8 21-44 28-36 0Z" fill="var(--tk-honey-soft)" /><path d="m22 33 4 2m12 0 4-2M28 41q4 4 8 0M12 37l9 2m22 0 9-2" /></>}
    {picture === 'book' && <><path d="M8 14c9-4 16-4 24 2v36c-8-6-15-6-24-2Zm48 0c-9-4-16-4-24 2v36c8-6 15-6 24-2Z" fill="var(--tk-clay-soft)" /><path d="M32 16v36M14 24c5-2 8-2 12 1m-12 6c5-2 8-2 12 1m-12 6c5-2 8-2 12 1m14-14c5-2 8-2 12 1m-12 6c5-2 8-2 12 1m-12 6c5-2 8-2 12 1" /></>}
    {picture === 'cup' && <><path d="M12 27h34v12a17 17 0 0 1-34 0Zm34 2h5c13 0 7 17-5 15" fill="var(--tk-clay-soft)" /><path d="M8 56h44M24 19c-8-8 8-8 0-16m12 16c-8-8 8-8 0-16M24 38h.1m11 0h.1m-10 7q5 4 9 0" /></>}
    {picture === 'flower' && <><path d="M32 23C14-1 4 23 23 30 0 39 22 60 31 40c11 22 32 1 10-9C64 22 45 1 32 23Z" fill="var(--tk-clay-soft)" /><circle cx="32" cy="31" r="8" fill="var(--tk-honey-soft)" /><path d="M32 42v17m0-7c12-12 22-5 0 3" /></>}
    {picture === 'leaf' && <><path d="M49 9C15 7 6 31 20 44 35 58 55 39 49 9Z" fill="var(--tk-sage-soft)" /><path d="M12 57 42 20m-17 22-5-12m10 7 14-1m-8-6-1-12" /></>}
    {picture === 'star' && <><path d="m32 7 8 16 18 3-13 13 3 18-16-9-16 9 3-18L6 26l18-3Z" fill="var(--tk-honey-soft)" /><path d="M25 31h.1m14 0h.1m-11 7q4 4 8 0" /></>}
  </svg>
}
