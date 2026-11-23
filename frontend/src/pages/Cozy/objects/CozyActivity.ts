export type CozyActivity = 'bubbles' | 'breathing' | 'memory' | 'zen' | 'ripples'
export type CozySuggestion = CozyActivity | 'wall' | 'companion'
export type BreakLength = 30 | 120 | 300 | 600
export type CozyPreferences = { readonly breakLength: BreakLength; readonly idleAnimation: boolean; readonly soundEnabled:boolean }
