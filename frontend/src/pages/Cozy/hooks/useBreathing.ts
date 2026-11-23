import { useEffect, useRef, useState } from 'react'
import { breathingPhase } from '../functions/breathing'
import type { BreathingPace } from '../functions/breathing'
type BreathState = { readonly status: 'ready' | 'running' | 'paused'; readonly elapsedMs: number }

export function useBreathing() {
  const [state, setState] = useState<BreathState>({ status: 'ready', elapsedMs: 0 })
  const [pace, setPace] = useState<BreathingPace>('gentle')
  const lastTick = useRef(0)
  useEffect(() => {
    if (state.status !== 'running') return
    lastTick.current = performance.now()
    const timer = window.setInterval(() => {
      const now = performance.now()
      const delta = now - lastTick.current
      lastTick.current = now
      setState(previous => previous.status === 'running' ? { ...previous, elapsedMs: previous.elapsedMs + delta } : previous)
    }, 200)
    return () => window.clearInterval(timer)
  }, [state.status])
  useEffect(() => {
    const onVisibility = () => {
      if (document.hidden) setState(previous => previous.status === 'running' ? { ...previous, status: 'paused' } : previous)
    }
    document.addEventListener('visibilitychange', onVisibility)
    return () => document.removeEventListener('visibilitychange', onVisibility)
  }, [])
  return { state, pace, phase: breathingPhase(state.elapsedMs, pace),
    begin: () => setState(previous => ({ ...previous, status: 'running' })),
    pause: () => setState(previous => ({ ...previous, status: 'paused' })),
    reset: () => setState({ status: 'ready', elapsedMs: 0 }),
    changePace: (next: BreathingPace) => { setPace(next); setState({ status: 'ready', elapsedMs: 0 }) } }
}
