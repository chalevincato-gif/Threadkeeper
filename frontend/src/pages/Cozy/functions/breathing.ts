export type BreathingPace = 'gentle' | 'slow'
export function breathingPhase(elapsedMs: number, pace: BreathingPace) {
  const inhale = pace === 'gentle' ? 4000 : 5000
  const exhale = pace === 'gentle' ? 6000 : 7000
  const position = Math.max(0, elapsedMs) % (inhale + exhale)
  const inward = position < inhale
  const progress = inward ? position / inhale : (position - inhale) / exhale
  return { phase: inward ? 'in' as const : 'out' as const, scale: inward ? 0.72 + progress * 0.28 : 1 - progress * 0.28 }
}
