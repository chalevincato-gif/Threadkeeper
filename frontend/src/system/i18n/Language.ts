export type Language = 'en' | 'zh'

export const supportedLanguages: Language[] = ['en', 'zh']

const storageKey = 'threadkeeper.language'

export function loadLanguage(): Language {
  try {
    const stored = window.localStorage.getItem(storageKey)
    if (stored === 'en' || stored === 'zh') return stored
  } catch {
    // localStorage can be unavailable; fall back to the browser preference.
  }
  return window.navigator.language.toLowerCase().startsWith('zh') ? 'zh' : 'en'
}

export function saveLanguage(language: Language): void {
  try {
    window.localStorage.setItem(storageKey, language)
  } catch {
    // Ignore storage failures; the choice still applies for this session.
  }
}
