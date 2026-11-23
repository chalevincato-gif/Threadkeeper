import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router-dom'

import { router } from '@/router'
import { I18nProvider } from '@/system/i18n/I18nProvider'
import { ThemeProvider } from '@/system/preferences/ThemeProvider'
import { applyTheme, loadTheme } from '@/system/preferences/Theme'

import './index.css'
import {AuthGate} from '@/components/AuthGate'

applyTheme(loadTheme())

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ThemeProvider>
      <I18nProvider>
        <AuthGate><RouterProvider router={router} /></AuthGate>
      </I18nProvider>
    </ThemeProvider>
  </StrictMode>,
)
