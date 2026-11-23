import type { ReactNode } from 'react'

type Tone = 'success' | 'error' | 'info'

const toneClasses: Record<Tone, string> = {
  success: 'bg-sage-soft text-sage ring-1 ring-sage/20',
  error: 'bg-danger-soft text-danger ring-1 ring-danger/20',
  info: 'bg-info-soft text-info ring-1 ring-info/20',
}

export function Notice({ tone = 'info', children }: { tone?: Tone; children: ReactNode }) {
  return <div role={tone === 'error' ? 'alert' : 'status'} className={`rounded-xl px-3.5 py-2.5 text-sm ${toneClasses[tone]}`}>{children}</div>
}
