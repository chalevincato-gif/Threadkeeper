import { useCallback, useEffect, useRef, useState } from 'react'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { FocusSession } from '@/objects/focus/FocusSession'
import { ListCommitmentFocusSessionsAPI } from '@/apis/focus/ListCommitmentFocusSessionsAPI'
export function useFocusSessions(commitmentId: CommitmentId) {
 const [sessions, setSessions] = useState<FocusSession[]>([])
 const [error, setError] = useState('')
 const [loading, setLoading] = useState(true)
 const [busy, setBusy] = useState(false)
 const locked=useRef(false)
 const refresh = useCallback(() => new ListCommitmentFocusSessionsAPI(commitmentId).send()
  .then(data => { setSessions(data); setError('') })
  .catch((e: unknown) => setError(e instanceof Error ? e.message : String(e)))
  .finally(() => setLoading(false)), [commitmentId])
 const running = sessions.some(s => s.status === 'running')
 useEffect(() => { void refresh(); const update=()=>{if(!document.hidden)void refresh()};const id = window.setInterval(update, running ? 15000 : 60000);window.addEventListener('focus',update); return () => {window.clearInterval(id);window.removeEventListener('focus',update)} }, [refresh,running])
 const run = (action: () => Promise<unknown>) => {
  if (locked.current) return
  locked.current=true
  setBusy(true); setError('')
  void action().then(()=>refresh()).catch((e: unknown) => setError(e instanceof Error ? e.message : String(e))).finally(() => {locked.current=false;setBusy(false)})
 }
 return { sessions, error, loading, busy, run, actualSeconds: sessions.reduce((sum,s) => sum + s.actualSeconds,0) }
}
