import { useContext } from 'react'
import { ThemeContext } from '@/system/preferences/ThemeProvider'
import type { ThemeValue } from '@/system/preferences/ThemeProvider'

export function useTheme(): ThemeValue {
  const value = useContext(ThemeContext)
  if (!value) throw new Error('useTheme must be used inside ThemeProvider')
  return value
}
