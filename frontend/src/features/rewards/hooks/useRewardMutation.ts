import { useRef, useState } from 'react'
import { APIError } from '@/system/api/apiRequest'
import { useI18n } from '@/system/i18n/useI18n'

export function useRewardMutation(onChanged: () => Promise<void>) {
  const { t } = useI18n()
  const lock = useRef(false)
  const retryAction = useRef<(() => Promise<unknown>) | null>(null)
  const [state, setState] = useState<{ kind: 'idle' | 'pending' | 'error' | 'uncertain'; message?: string }>({ kind: 'idle' })
  const run = (action: () => Promise<unknown>): Promise<boolean> => {
    if (lock.current) return Promise.resolve(false)
    lock.current = true
    retryAction.current = action
    setState({ kind: 'pending' })
    return action().then(() => {
      retryAction.current = null
      setState({ kind: 'idle' })
      void onChanged()
      return true
    }, (error: unknown) => {
      const uncertain = error instanceof APIError && ['NETWORK_ERROR', 'TIMEOUT', 'MALFORMED_RESPONSE'].includes(error.code)
      setState({ kind: uncertain ? 'uncertain' : 'error', message: uncertain ? t('rewards.uncertain') :
        error instanceof APIError && error.status === 409 ? t('rewards.conflict') : error instanceof Error ? error.message : t('rewards.failed') })
      if (!uncertain) retryAction.current = null
      void onChanged()
      return false
    }).finally(() => { lock.current = false })
  }
  return { state, busy: state.kind === 'pending', uncertain: state.kind === 'uncertain', run,
    retry: () => { const action = retryAction.current; if (action) void run(action) } }
}
