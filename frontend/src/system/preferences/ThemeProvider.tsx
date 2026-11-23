import { createContext, useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { applyTheme, loadTheme, saveTheme, themes } from '@/system/preferences/Theme'
import type { ResolvedTheme, Theme } from '@/system/preferences/Theme'

export interface ThemeValue {
  theme: Theme
  resolvedTheme: ResolvedTheme
  setTheme: (theme: Theme) => void
  toggleTheme: () => void
}

export const ThemeContext = createContext<ThemeValue | null>(null)

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [theme, setThemeState] = useState<Theme>(loadTheme)
  const resolvedTheme = theme

  useEffect(() => {
    applyTheme(resolvedTheme)
    saveTheme(theme)
  }, [resolvedTheme, theme])

  const setTheme = useCallback((next: Theme) => {
    setThemeState(next)
  }, [])

  const toggleTheme = useCallback(() => {
    setThemeState(previous => themes[(themes.indexOf(previous)+1)%themes.length])
  }, [])

  const value = useMemo<ThemeValue>(
    () => ({ theme, resolvedTheme, setTheme, toggleTheme }),
    [theme, resolvedTheme, setTheme, toggleTheme],
  )

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}
