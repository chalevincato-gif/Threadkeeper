import {brandIcon} from './brandIcon.ts'
export const themes = ['cozy-dark', 'sage-study', 'clear-system'] as const
export type Theme = typeof themes[number]
export type ResolvedTheme = Theme

const storageKey = 'threadkeeper.theme'

/** Legacy migration is confined to the appearance key; all other settings are untouched. */
export function normalizeTheme(stored: string | null): Theme {
  if (stored === 'cozy-dark' || stored === 'dark') return 'cozy-dark'
  if (stored === 'clear-system' || stored === 'system') return 'clear-system'
  return 'sage-study'
}

export function loadTheme(): Theme {
  try {
    const stored = window.localStorage.getItem(storageKey)
    return normalizeTheme(stored)
  } catch {
    // Storage is optional; use Sage Study for this session.
  }
  return 'sage-study'
}

export function saveTheme(theme: Theme): void {
  try {
    window.localStorage.setItem(storageKey, theme)
  } catch {
    // Ignore storage failures; the theme still applies for this session.
  }
}

export function applyTheme(theme: ResolvedTheme): void {
  document.documentElement.dataset.theme = theme
  const styles=getComputedStyle(document.documentElement)
  const color=(name:string)=>styles.getPropertyValue(`--tk-${name}`).trim()
  const icon=document.querySelector<HTMLLinkElement>('link[rel="icon"]')
  if(icon&&color('clay'))icon.href=brandIcon(color('clay'),color('surface'),color('clay-soft'))
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content',color('canvas'))
}
