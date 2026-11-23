import type { ReactNode } from 'react'

export function Card({
  children,
  className = '',
  tone,
}: {
  children: ReactNode
  className?: string
  tone?: 'clay' | 'honey' | 'sage' | 'info'
}) {
  const toneClass =
    tone === 'clay'
      ? 'border-clay/25 bg-clay-soft/40'
      : tone === 'honey'
        ? 'border-honey/25 bg-honey-soft/50'
        : tone === 'sage'
          ? 'border-sage/25 bg-sage-soft/50'
          : tone === 'info'
            ? 'border-info/25 bg-info-soft/50'
            : 'border-line bg-surface'
  return (
    <div className={`rounded-2xl border p-5 shadow-[var(--tk-shadow)] ${toneClass} ${className}`}>
      {children}
    </div>
  )
}
