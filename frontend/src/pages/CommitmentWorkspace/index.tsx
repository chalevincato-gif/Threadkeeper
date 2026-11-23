import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import { useNavigate, useParams } from 'react-router-dom'
import { AddDependencyAPI } from '@/apis/commitments/AddDependencyAPI'
import { CompleteCommitmentAPI } from '@/apis/commitments/CompleteCommitmentAPI'
import { DeleteCommitmentAPI } from '@/apis/commitments/DeleteCommitmentAPI'
import { RemoveDependencyAPI } from '@/apis/commitments/RemoveDependencyAPI'
import { ReopenCommitmentAPI } from '@/apis/commitments/ReopenCommitmentAPI'
import { UpdateCommitmentAPI } from '@/apis/commitments/UpdateCommitmentAPI'
import { Notice } from '@/components/ui/Notice'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import { useCommitmentWorkspace } from '@/pages/CommitmentWorkspace/hooks/useCommitmentWorkspace'
import { WorkspaceHeader } from '@/pages/CommitmentWorkspace/components/WorkspaceHeader'
import { RiskPanel } from '@/pages/CommitmentWorkspace/components/RiskPanel'
import { PlanBPanel } from '@/pages/CommitmentWorkspace/components/PlanBPanel'
import { DependencyPanel } from '@/pages/CommitmentWorkspace/components/DependencyPanel'
import { WaitingPanel } from '@/pages/CommitmentWorkspace/components/WaitingPanel'
import { EditPanel } from '@/pages/CommitmentWorkspace/components/EditPanel'
import { FocusPanel } from './components/FocusPanel'
import { TaskRewardPanel } from './components/TaskRewardPanel'

export default function CommitmentWorkspace() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const { t, language } = useI18n()
  const workspace = useCommitmentWorkspace(id)
  const {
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
  } = workspace

  if (state.status === 'loading') return <div className="text-soft">{t('common.loading')}</div>
  if (state.status === 'error') return <Notice tone="error">{state.message}</Notice>

  const { detail, all } = state
  const { commitment, risk, blockedBy, blocking, waitingItems } = detail
  const blockerCandidates = all.filter(
    (candidate) =>
      candidate.id !== commitment.id &&
      candidate.status !== 'completed' &&
      candidate.status !== 'cancelled' &&
      !blockedBy.some((blocker) => blocker.id === candidate.id),
  )

  const deleteCommitment = () => {
    if (!window.confirm(t('workspace.confirmDelete'))) return
    void run(async () => {
      await sendAPI(new DeleteCommitmentAPI(commitment.id))
      navigate('/commitments')
    })
  }

  return (
    <fieldset disabled={busy} aria-busy={busy} className="min-w-0 space-y-5">
      <WorkspaceHeader
        commitment={commitment}
        risk={risk}
        onChangeStatus={(status) => void changeStatus(commitment.id, status)}
        onComplete={() => void run(() => sendAPI(new CompleteCommitmentAPI(commitment.id)), t('commitments.noticeCompleted'))}
        onReopen={() => void run(() => sendAPI(new ReopenCommitmentAPI(commitment.id)), t('commitments.noticeReopened'))}
        onDelete={deleteCommitment}
      />

      {actionError && <Notice tone="error">{actionError}</Notice>}
      {actionMessage && <Notice tone="success">{actionMessage}</Notice>}


      <FocusPanel commitment={commitment} />
      <TaskRewardPanel key={commitment.id} commitment={commitment} />

      <details className="rounded-xl border border-line bg-surface p-4"><summary className="text-sm font-medium">{language==='zh'?"备用计划 · Plan B / Plan C":"Backup plans · Plan B / Plan C"}</summary><div className="mt-4">
      <PlanBPanel
        riskLevel={risk.level}
        planBText={planBText}
        planBMessage={planBMessage}
        onTextChange={setPlanBText}
        onSave={() => void savePlanB(commitment.id)}
      />

      </div></details>
      <details className="rounded-xl border border-line bg-surface p-4"><summary className="text-sm font-medium">{language==='zh'?"更多选项 · 前置任务、风险与等待":"More options · prerequisites, risk & waiting"}</summary><div className="mt-4 space-y-5"><RiskPanel commitment={commitment} risk={risk}/>
      <div className="grid gap-5 lg:grid-cols-2">
        <DependencyPanel
          blockedBy={blockedBy}
          blocking={blocking}
          blockerCandidates={blockerCandidates}
          selectedBlocker={selectedBlocker}
          onSelectBlocker={setSelectedBlocker}
          onAdd={() =>
            void run(async () => {
              await sendAPI(new AddDependencyAPI(commitment.id, toCommitmentId(selectedBlocker)))
              setSelectedBlocker('')
            }, t('workspace.deps.added'))
          }
          onRemove={(blockerId) =>
            void run(() => sendAPI(new RemoveDependencyAPI(commitment.id, blockerId)), t('workspace.deps.removed'))
          }
        />

        <WaitingPanel waitingItems={waitingItems} commitment={commitment} onChanged={refreshWaiting} />

      </div>

      </div></details>
      <details id="edit" open={window.location.hash==='#edit'} className="rounded-xl border border-line bg-surface p-4"><summary className="text-sm font-medium">{language==='zh'?"编辑任务详情":"Edit task details"}</summary><div className="mt-4">
      {editForm && (
        <EditPanel
          editForm={editForm}
          onFormChange={setEditForm}
          onSave={() =>
            void run(
              () =>
                sendAPI(
                  new UpdateCommitmentAPI({
                    id: commitment.id,
                    estimatedMinutes: editForm.estimatedMinutes === '' ? null : Number(editForm.estimatedMinutes),
                    title: editForm.title,
                    description: editForm.description,
                    area: editForm.area,
                    priority: editForm.priority,
                    deadline: editForm.deadline || null,
                    consequenceOfDelay: editForm.consequenceOfDelay,
                    nextAction: editForm.nextAction,
                    nextActionDate: editForm.nextActionDate || null,
                  }),
                ),
              t('workspace.editSaved'),
            )
          }
        />
      )}
      </div></details>
    </fieldset>
  )
}
