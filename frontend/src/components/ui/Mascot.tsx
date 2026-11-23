// Threadkeeper's little companion: a spool of thread with a calm face.
// Rendered in currentColor-free token colors so it works in both themes.
export function Mascot({ mood = 'calm', className = 'h-12 w-12' }: { mood?: 'calm' | 'happy' | 'curious' | 'sleepy'; className?: string }) {
  return (
    <svg viewBox="0 0 48 48" fill="none" aria-hidden="true" className={className}>
      {/* thread trail */}
      <path
        d="M34 38c5 2 8-1 8-4 0-4-6-3-6 1"
        stroke="var(--tk-clay)"
        strokeWidth="1.6"
        strokeLinecap="round"
      />
      {/* spool body */}
      <path
        d="M16 12h16l3 12-3 12H16l-3-12 3-12Z"
        fill="var(--tk-clay-soft)"
        stroke="var(--tk-clay)"
        strokeWidth="1.8"
        strokeLinejoin="round"
      />
      {/* spool caps */}
      <path d="M14 12h20" stroke="var(--tk-clay)" strokeWidth="3.4" strokeLinecap="round" />
      <path d="M14 36h20" stroke="var(--tk-clay)" strokeWidth="3.4" strokeLinecap="round" />
      {/* wrapped thread lines */}
      <path d="M15.5 19h17M14.8 24h18.4M15.5 29h17" stroke="var(--tk-clay)" strokeWidth="1.2" strokeLinecap="round" opacity="0.55" />
      {/* face */}
      {mood === 'happy' ? (
        <>
          <path d="M20 22.2c.7-1 1.9-1 2.6 0M25.4 22.2c.7-1 1.9-1 2.6 0" stroke="var(--tk-ink)" strokeWidth="1.5" strokeLinecap="round" />
          <path d="M21.5 26.5c1.6 1.6 3.4 1.6 5 0" stroke="var(--tk-ink)" strokeWidth="1.5" strokeLinecap="round" />
        </>
      ) : mood === 'sleepy' ? (
        <>
          <path d="M20 22.5h2.6m2.8 0H28" stroke="var(--tk-ink)" strokeWidth="1.5" strokeLinecap="round" />
          <circle cx="24" cy="27" r="1.3" stroke="var(--tk-ink)" strokeWidth="1.2" />
        </>
      ) : mood === 'curious' ? (
        <>
          <circle cx="21.3" cy="22.2" r="1.05" fill="var(--tk-ink)" />
          <circle cx="26.7" cy="21.5" r="1.5" fill="var(--tk-ink)" />
          <path d="M22.5 27q2-2 4 0" stroke="var(--tk-ink)" strokeWidth="1.5" strokeLinecap="round" />
        </>
      ) : (
        <>
          <circle cx="21.3" cy="22.2" r="1.05" fill="var(--tk-ink)" />
          <circle cx="26.7" cy="22.2" r="1.05" fill="var(--tk-ink)" />
          <path d="M22 26.8h4" stroke="var(--tk-ink)" strokeWidth="1.5" strokeLinecap="round" />
        </>
      )}
    </svg>
  )
}
