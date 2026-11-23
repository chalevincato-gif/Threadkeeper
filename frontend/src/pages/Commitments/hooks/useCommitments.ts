import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentWithRisk } from '@/objects/commitments/apiTypes/CommitmentWithRisk'
import { CompleteCommitmentAPI } from '@/apis/commitments/CompleteCommitmentAPI'
import { DeleteCommitmentAPI } from '@/apis/commitments/DeleteCommitmentAPI'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import { ReopenCommitmentAPI } from '@/apis/commitments/ReopenCommitmentAPI'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import { filters, matches } from '../functions/filters'
import { usePlanningPreferences } from '@/system/time/usePlanningPreferences'
import { useLocalClock } from '@/system/time/useLocalClock'
import type { Filter } from '../functions/filters'

export function useCommitments() {
  const { t } = useI18n()
  const [keyword, setKeyword] = useState('')
  const [items, setItems] = useState<CommitmentWithRisk[]>([])
  const [filter, setFilter] = useState<Filter>('all')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)

  const requestVersion=useRef(0)
  const actionPending=useRef(false)
  const load = useCallback(
    async (search: string, showSpinner = false) => {
      const version=++requestVersion.current
      if (showSpinner) setLoading(true)
      try {
        const response = await sendAPI(new ListCommitmentsAPI(search))
        if(version!==requestVersion.current) return
        setItems(response.commitments)
        setError(null)
      } catch {
        if(version===requestVersion.current) setError(t('err.loadCommitments'))
      } finally {
        if(version===requestVersion.current) setLoading(false)
      }
    },
    [t],
  )

  useEffect(() => {
    void Promise.resolve().then(()=>load('', true))
    return ()=>{requestVersion.current+=1}
  }, [load])

  const runAction = async (id: CommitmentId, action: () => Promise<unknown>, successMessage: string) => {
    if(actionPending.current) return
    actionPending.current=true
    setBusyId(id)
    setError(null)
    setNotice(null)
    try {
      await action()
      await load(keyword)
      setNotice(successMessage)
    } catch {
      setError(t('err.actionFailed'))
    } finally {
      actionPending.current=false
      setBusyId(null)
    }
  }

  const complete = (id: CommitmentId) =>
    runAction(id, () => sendAPI(new CompleteCommitmentAPI(id)), t('commitments.noticeCompleted'))

  const reopen = (id: CommitmentId) => runAction(id, () => sendAPI(new ReopenCommitmentAPI(id)), t('commitments.noticeReopened'))

  const remove = (id: CommitmentId) => {
    if (!window.confirm(t('commitments.confirmDelete'))) return
    void runAction(id, () => sendAPI(new DeleteCommitmentAPI(id)), t('commitments.noticeDeleted'))
  }

  const {zone}=usePlanningPreferences()
  const clock=useLocalClock(zone)
  const today=clock?.date??''
  const counts = useMemo(() => Object.fromEntries(
    filters.map(item => [item.id, items.filter(view => matches(view, item.id, today)).length]),
  ) as Record<Filter, number>, [items,today])

  const visible = useMemo(() => items.filter((view) => matches(view, filter, today)), [items, filter,today])

 return {keyword,setKeyword,items,filter,setFilter,loading,error,notice,busyId,load,complete,reopen,remove,counts,visible,today}
}
