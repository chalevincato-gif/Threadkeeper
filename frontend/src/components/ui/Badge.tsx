import type { ReactNode } from 'react'

export type BadgeTone = 'gray' | 'blue' | 'amber' | 'red' | 'green' | 'clay'

const toneClasses: Record<BadgeTone, string> = {
  gray: 'bg-muted text-soft ring-1 ring-line',
  blue: 'bg-info-soft text-info',
  amber: 'bg-honey-soft text-honey',
  red: 'bg-danger-soft text-danger',
  green: 'bg-sage-soft text-sage',
  clay: 'bg-clay-soft text-clay',
}

export function Badge({ tone = 'gray', children }: { tone?: BadgeTone; children: ReactNode }) {
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium tracking-wide ${toneClasses[tone]}`}
    >
      {children}
    </span>
  )
}
