import { toCommitmentId, type CommitmentId } from '@/objects/commitments/CommitmentId'
import { useCallback, useEffect, useRef, useState } from 'react'
import { ChangeCommitmentStatusAPI } from '@/apis/commitments/ChangeCommitmentStatusAPI'
import { GetCommitmentDetailAPI } from '@/apis/commitments/GetCommitmentDetailAPI'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import { SavePlanBAPI } from '@/apis/commitments/SavePlanBAPI'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentDetailResponse } from '@/objects/commitments/apiTypes/CommitmentDetailResponse'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { CommitmentStatus } from '@/objects/commitments/CommitmentStatus'
import { toEditForm } from '@/pages/CommitmentWorkspace/objects/CommitmentEditForm'
import type { CommitmentEditForm } from '@/pages/CommitmentWorkspace/objects/CommitmentEditForm'

export type WorkspacePageState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; detail: CommitmentDetailResponse; all: CommitmentRecord[] }

const statusKeys = {
  active: 'status.active',
  waiting: 'status.waiting',
  blocked: 'status.blocked',
  completed: 'status.completed',
  cancelled: 'status.cancelled',
} as const

export function useCommitmentWorkspace(routeId: string | undefined) {
  const id = routeId ? toCommitmentId(routeId) : undefined
  const { t } = useI18n()
  const [state, setState] = useState<WorkspacePageState>({ status: 'loading' })
  const [editForm, setEditForm] = useState<CommitmentEditForm | null>(null)
  const [selectedBlocker, setSelectedBlocker] = useState('')
  const [busy, setBusy] = useState(false)
  const locked = useRef(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [actionMessage, setActionMessage] = useState<string | null>(null)
  const [planBText, setPlanBText] = useState('')
  const [planBMessage, setPlanBMessage] = useState<string | null>(null)

  const load = useCallback(async () => {
    if (!id) return
    try {
      const [detail, list] = await Promise.all([
        sendAPI(new GetCommitmentDetailAPI(id)),
        sendAPI(new ListCommitmentsAPI('')),
      ])
      setState({
        status: 'ready',
        detail,
        all: list.commitments.map((view) => view.commitment),
      })
      setEditForm(toEditForm(detail.commitment))
      setPlanBText(detail.commitment.planB)
    } catch {
      setState({ status: 'error', message: t('err.loadWorkspace') })
    }
  }, [id, t])

  useEffect(() => {
    void load()
  }, [load])

  const run = async (action: () => Promise<unknown>, successMessage?: string) => {
    if (locked.current) return
    locked.current = true
    setBusy(true)
    setActionError(null)
    setActionMessage(null)
    try {
      await action()
      await load()
      if (successMessage) setActionMessage(successMessage)
    } catch {
      setActionError(t('err.actionFailed'))
    } finally {
      locked.current = false
      setBusy(false)
    }
  }

  const savePlanB = async (commitmentId: CommitmentId) => {
    if (locked.current) return
    locked.current = true
    setBusy(true)
    setActionError(null)
    setPlanBMessage(null)
    try {
      await sendAPI(new SavePlanBAPI(commitmentId, planBText))
      await load()
      setPlanBMessage(t('workspace.planB.saved'))
    } catch {
      setActionError(t('err.actionFailed'))
    } finally {
      locked.current = false
      setBusy(false)
    }
  }

  const changeStatus = async (commitmentId: CommitmentId, status: CommitmentStatus) => {
    if (locked.current) return
    locked.current = true
    setBusy(true)
    setActionError(null)
    setActionMessage(null)
    try {
      await sendAPI(new ChangeCommitmentStatusAPI(commitmentId, status))
      await load()
      setActionMessage(t('workspace.statusChanged', { status: t(statusKeys[status]) }))
    } catch {
      setActionError(t('err.actionFailed'))
    } finally {
      locked.current = false
      setBusy(false)
    }
  }

  const refreshWaiting = async () => {
    if (!id) throw new Error('Missing commitment')
    const detail = await sendAPI(new GetCommitmentDetailAPI(id))
    setState(previous => previous.status === 'ready' ? { ...previous, detail } : previous)
  }

  return {
    state,
    busy,
    editForm,
    setEditForm,
    selectedBlocker,
    setSelectedBlocker,
    refreshWaiting,
    actionError,
    actionMessage,
    planBText,
    setPlanBText,
    planBMessage,
    run,
    savePlanB,
    changeStatus,
  }
}
