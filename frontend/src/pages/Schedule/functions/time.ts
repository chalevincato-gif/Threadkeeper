export function localParts(instant: string, zone: string): string {
  const parts = new Intl.DateTimeFormat('sv-SE', { timeZone: zone, year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23' }).format(new Date(instant))
  return parts.replace(' ', 'T')
}
// Resolve local input without relying on the browser timezone. Reject gaps for once
// inputs; weekly endpoint gap/overlap resolution belongs to the server engine.
export function localInstant(local: string, zone: string): string {
  const normalized = local.length === 16 ? `${local}:00` : local
  const nominal = Date.parse(`${normalized}Z`)
  const offsets = [-86400000, 0, 86400000].map(delta => {
    const sample = nominal + delta
    return Date.parse(`${localParts(new Date(sample).toISOString(), zone)}Z`) - sample
  })
  const candidates = offsets.map(offset => nominal - offset)
    .filter(value => localParts(new Date(value).toISOString(), zone) === normalized)
  if (!candidates.length) throw new Error('SCHEDULE_LOCAL_TIME')
  return new Date(Math.min(...candidates)).toISOString()
}
export function datePlus(date: string, days: number): string {
  return new Date(Date.parse(`${date}T12:00:00Z`) + days * 86400000).toISOString().slice(0, 10)
}
export function monday(date: string): string {
  return datePlus(date, -((new Date(`${date}T12:00:00Z`).getUTCDay() + 6) % 7))
}
export function overlaps(a: { start: string; end: string }, b: { start: string; end: string }): boolean {
  return Date.parse(a.start) < Date.parse(b.end) && Date.parse(b.start) < Date.parse(a.end)
}
