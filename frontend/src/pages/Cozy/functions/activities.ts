import type { BreakLength, CozySuggestion } from '../objects/CozyActivity'
import type { MessageKey } from '@/system/i18n/messages'

export const breakLengths: readonly BreakLength[] = [30, 120, 300, 600]
export function suggestActivities(length: BreakLength): readonly CozySuggestion[] {
  switch (length) {
    case 30: return ['companion', 'wall']
    case 120: return ['bubbles', 'breathing']
    case 300: return ['memory', 'breathing']
    case 600: return ['wall', 'memory']
  }
}
export function greeting(hour: number): MessageKey {
  return hour < 12 && hour >= 5 ? 'cozy.morning' : hour < 18 && hour >= 12 ? 'cozy.afternoon' : 'cozy.evening'
}
export const encouragements: readonly MessageKey[] = ['cozy.note0', 'cozy.note1', 'cozy.note2', 'cozy.note3', 'cozy.note4', 'cozy.note5']
export function nextNote(current: number, sample: number): number {
  return (current + 1 + Math.floor(Math.max(0, Math.min(sample, 0.999999)) * (encouragements.length - 1))) % encouragements.length
}
export function seasonForMonth(month: number): 'spring' | 'summer' | 'autumn' | 'winter' {
  return month >= 2 && month <= 4 ? 'spring' : month >= 5 && month <= 7 ? 'summer' : month >= 8 && month <= 10 ? 'autumn' : 'winter'
}
