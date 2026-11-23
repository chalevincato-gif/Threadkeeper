import { useEffect, useState } from 'react'

/** A display projection only. Server measurements and transitions own saved duration. */
export function SessionClock({ seconds, measuredAt, running }: { seconds: number; measuredAt?: string; running: boolean }) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => { if (!running) return; const id = window.setInterval(() => setNow(Date.now()), 1000); return () => window.clearInterval(id) }, [running])
  const total = Math.floor(seconds + (running && measuredAt ? Math.max(0, (now - Date.parse(measuredAt)) / 1000) : 0))
  return <span className="font-mono text-5xl font-medium tracking-tight tabular-nums sm:text-6xl">{String(Math.floor(total / 60)).padStart(2,'0')}<span className="text-soft/50">:</span>{String(total % 60).padStart(2,'0')}</span>
}
