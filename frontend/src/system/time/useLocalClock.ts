import { useEffect, useState } from 'react'
import { todayLocalDate } from './localDate'

// The external clock is sampled by an effect; render consumes an immutable snapshot.
export function useLocalClock(zone?: string) {
  const [clock, setClock] = useState<{ date: string; hour: number } | null>(null)
  useEffect(() => {
    const refresh = () => {
      const now = new Date()
      setClock({
        date: zone ? new Intl.DateTimeFormat('sv-SE', {timeZone:zone,year:'numeric',month:'2-digit',day:'2-digit'}).format(now) : todayLocalDate(now),
        hour: zone ? Number(new Intl.DateTimeFormat('en-GB',{timeZone:zone,hour:'2-digit',hourCycle:'h23'}).format(now)) : now.getHours(),
      })
    }
    refresh()
    const timer = window.setInterval(refresh, 60_000)
    return () => window.clearInterval(timer)
  }, [zone])
  return clock
}
