import type { ReactNode } from 'react'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'

export function EmptyState({
  title,
  body,
  action,
  icon,
  mascot,
}: {
  title?: ReactNode
  body: ReactNode
  action?: ReactNode
  icon?: ReactNode
  mascot?: 'calm' | 'happy'
}) {
  return (
    <div className="rounded-2xl border border-dashed border-line bg-surface/60 px-6 py-9 text-center">
      {icon ? (
        <div className="mx-auto mb-3 flex h-10 w-10 items-center justify-center rounded-full bg-muted text-soft">{icon}</div>
      ) : mascot ? (
        <div className="mx-auto mb-2.5 flex justify-center">
          <Mascot mood={mascot} />
        </div>
      ) : null}
      {title && <div className="font-display text-base text-ink">{title}</div>}
      <p className="mx-auto mt-1 max-w-md text-sm leading-relaxed text-soft">{body}</p>
      {action && <div className="mt-4 flex justify-center">{action}</div>}
    </div>
  )
}
