import { createBrowserRouter } from 'react-router-dom'
import { Suspense } from 'react'

import AppLayout from '@/pages/AppLayout'
import Dashboard from '@/pages/Dashboard'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <Suspense fallback={<div role="status" className="p-6">Loading / 加载中…</div>}><AppLayout /></Suspense>,
    children: [
      { path: 'insights', lazy: async () => ({ Component: (await import('@/pages/Insights')).default }) },
      { path: 'rescue', lazy: async () => ({ Component: (await import('@/pages/Rescue')).default }) },
      { path: 'semester', lazy: async () => ({ Component: (await import('@/pages/Semester')).default }) },
      { path: 'cozy', lazy: async () => ({ Component: (await import('@/pages/Cozy')).default }) },
      { path: 'rewards', lazy: async () => ({ Component: (await import('@/pages/Rewards')).default }) },
      { index: true, element: <Dashboard /> },
      { path: 'schedule', lazy: async () => ({ Component: (await import('@/pages/Schedule')).default }) },
      { path: 'today', lazy: async () => ({ Component: (await import('@/pages/Today')).default }) },
      { path: 'inbox', lazy: async () => ({ Component: (await import('@/pages/Inbox')).default }) },
      { path: 'commitments', lazy: async () => ({ Component: (await import('@/pages/Commitments')).default }) },
      { path: 'commitments/:id', lazy: async () => ({ Component: (await import('@/pages/CommitmentWorkspace')).default }) },
      { path: 'waiting', lazy: async () => ({ Component: (await import('@/pages/WaitingOn')).default }) },
      { path: 'timeline', lazy: async () => ({ Component: (await import('@/pages/Timeline')).default }) },
      { path: 'decisions', lazy: async () => ({ Component: (await import('@/pages/FrictionDecisions')).default }) },
      { path: 'review', lazy: async () => ({ Component: (await import('@/pages/WeeklyReview')).default }) },
      { path: 'settings', lazy: async () => ({ Component: (await import('@/pages/Settings')).default }) },
    ],
  },
])
