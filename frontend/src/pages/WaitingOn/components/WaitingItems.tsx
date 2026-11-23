import { toCommitmentId } from '@/objects/commitments/CommitmentId'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
import type { WaitingItemId } from '@/objects/commitments/WaitingItemId'
import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { CreateWaitingItemAPI } from '@/apis/commitments/CreateWaitingItemAPI'
import { UpdateWaitingItemAPI } from '@/apis/commitments/UpdateWaitingItemAPI'
import { RecordFollowUpAPI } from '@/apis/commitments/RecordFollowUpAPI'
import { MarkWaitingReceivedAPI } from '@/apis/commitments/MarkWaitingReceivedAPI'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import { useLocalClock } from '@/system/time/useLocalClock'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

const fieldClass = 'w-full rounded-lg border border-line bg-surface px-3 py-2 text-sm text-ink focus:border-clay focus:outline-none'
type WaitingFilter = 'pending' | 'overdue' | 'received' | 'all'
type Editor = { kind: 'create' | 'edit' | 'follow'; id: WaitingItemId | null; commitmentId: CommitmentId | '';  person: string; expected: string; requestDate: string; followUpDate: string; activityDate: string }

export function WaitingItems({ items, commitments, onChanged, initialFilter = 'pending' }: {
  items: WaitingItemRecord[]; commitments: CommitmentRecord[]; onChanged: () => Promise<void>; initialFilter?: WaitingFilter
}) {
  const { t } = useI18n()
  const [filter, setFilter] = useState(initialFilter)
  const [commitmentFilter, setCommitmentFilter] = useState('')
  const [search, setSearch] = useState('')
  const [editor, setEditor] = useState<Editor | null>(null)
  const [busy, setBusy] = useState(false)
  const locked = useRef(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [needsRefresh, setNeedsRefresh] = useState(false)
  const clock = useLocalClock()
  const today = clock?.date ?? ''
  const openCommitments = commitments.filter(c => c.status !== 'completed' && c.status !== 'cancelled')
  const names = new Map(commitments.map(c => [c.id, c.title]))
  const shown = items.filter(item => {
    const matchesStatus = filter === 'all' || (filter === 'overdue' ? item.status === 'pending' && item.followUpDate < today : item.status === filter)
    return matchesStatus && (!commitmentFilter || item.commitmentId === commitmentFilter) &&
      `${item.personOrOrganization} ${item.expectedDescription} ${names.get(item.commitmentId) ?? ''}`.toLocaleLowerCase().includes(search.trim().toLocaleLowerCase())
  })
  const open = (kind: Editor['kind'], item?: WaitingItemRecord) => {
    setError(null); setNotice(null)
    setEditor({ kind, id: item?.id ?? null, commitmentId: item?.commitmentId ?? openCommitments[0]?.id ?? '', person: item?.personOrOrganization ?? '', expected: item?.expectedDescription ?? '', requestDate: item?.requestDate ?? today, followUpDate: kind === 'follow' ? '' : item?.followUpDate ?? today, activityDate: today })
  }
  const mutate = async (action: () => Promise<unknown>, message: string) => {
    if (locked.current) return
    locked.current = true; setBusy(true); setError(null); setNotice(null)
    try {
      await action()
      setEditor(null)
      try { await onChanged(); setNotice(message); setNeedsRefresh(false) }
      catch { setNeedsRefresh(true); setError(t('waiting.refreshFailed')) }
    } catch { setError(t('waiting.failed')) }
    finally { locked.current = false; setBusy(false) }
  }
  const retry = async () => {
    if (locked.current) return
    locked.current = true; setBusy(true)
    try { await onChanged(); setNeedsRefresh(false); setError(null) }
    catch { setError(t('waiting.refreshFailed')) }
    finally { locked.current = false; setBusy(false) }
  }
  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (!editor) return
    const e = editor
    const item = items.find(i => i.id === e.id)
    const invalid = e.kind === 'follow'
      ? !e.activityDate || !e.followUpDate || e.activityDate > today || e.activityDate < e.requestDate || e.activityDate < (item?.lastFollowUpDate ?? '') || e.followUpDate <= e.activityDate
      : !e.commitmentId || !e.person.trim() || e.person.trim().length > 160 || !e.expected.trim() || !e.requestDate || !e.followUpDate || e.requestDate > today || e.followUpDate < e.requestDate || (!!item?.lastFollowUpDate && (e.requestDate > item.lastFollowUpDate || e.followUpDate < item.lastFollowUpDate))
    if (invalid) { setError(t('waiting.invalid')); return }
    void mutate(() => {
      if (e.kind === 'follow') return sendAPI(new RecordFollowUpAPI(e.id!, e.activityDate, e.followUpDate))
      if (e.kind === 'edit') return sendAPI(new UpdateWaitingItemAPI(e.id!, e.person, e.expected, e.requestDate, e.followUpDate))
      return sendAPI(new CreateWaitingItemAPI({ commitmentId: toCommitmentId(e.commitmentId), personOrOrganization: e.person, expectedDescription: e.expected, requestDate: e.requestDate, followUpDate: e.followUpDate }))
    }, t(e.kind === 'follow' ? 'waiting.logged' : 'waiting.saved'))
  }
  if (!clock) return <div className="text-soft">{t('common.loading')}</div>
  return <div className="space-y-3" aria-busy={busy}>
    {error && <div role="alert"><Notice tone="error">{error}</Notice></div>}
    {notice && <div role="status"><Notice tone="success">{notice}</Notice></div>}
    {needsRefresh && <Button disabled={busy} onClick={() => void retry()}>{t('waiting.retry')}</Button>}
    <fieldset disabled={busy || needsRefresh} className="space-y-3">
      <div className="flex flex-wrap gap-2">
        <label className="min-w-32 flex-1 text-sm text-soft">{t('waiting.filter')}
          <select className={fieldClass} value={filter} onChange={e => setFilter(e.target.value as WaitingFilter)}>
            <option value="pending">{t('waitingItem.pending')}</option><option value="overdue">{t('waiting.overdue')}</option>
            <option value="received">{t('waitingItem.received')}</option><option value="all">{t('waiting.all')}</option>
          </select>
        </label>
        {commitments.length > 1 && <label className="min-w-32 flex-1 text-sm text-soft">{t('waiting.commitment')}
          <select className={fieldClass} value={commitmentFilter} onChange={e => setCommitmentFilter(e.target.value)}>
            <option value="">{t('waiting.all')}</option>{commitments.map(c => <option key={c.id} value={c.id}>{c.title}</option>)}
          </select>
        </label>}
      </div>
      <label className="block text-sm text-soft">{t('waiting.search')}<input className={fieldClass} type="search" value={search} onChange={e => setSearch(e.target.value)} /></label>
      <Button onClick={() => open('create')} disabled={!openCommitments.length}>{t('waiting.new')}</Button>
      {!openCommitments.length && <p className="text-sm text-soft">{t('waiting.noCommitments')}</p>}
      {editor && <form onSubmit={submit} className="space-y-3 rounded-xl border border-line bg-muted/50 p-4">
        <h3 className="font-medium text-ink">{t(editor.kind === 'follow' ? 'waiting.log' : editor.kind === 'edit' ? 'waiting.edit' : 'waiting.new')}</h3>
        {editor.kind === 'follow' ? <>
          <p className="text-sm text-soft">{editor.person} · {editor.expected}</p>
          <label className="block text-sm text-soft">{t('waiting.activity')}<input required type="date" className={fieldClass} min={items.find(i => i.id === editor.id)?.lastFollowUpDate ?? editor.requestDate} max={today} value={editor.activityDate} onChange={e => setEditor({ ...editor, activityDate: e.target.value })} /></label>
        </> : <>
          {editor.kind === 'create' && <label className="block text-sm text-soft">{t('waiting.commitment')}<select required className={fieldClass} value={editor.commitmentId} onChange={e => setEditor({ ...editor, commitmentId: toCommitmentId(e.target.value) })}>{openCommitments.map(c => <option key={c.id} value={c.id}>{c.title}</option>)}</select></label>}
          <label className="block text-sm text-soft">{t('workspace.waiting.personPlaceholder')}<input required maxLength={160} className={fieldClass} value={editor.person} onChange={e => setEditor({ ...editor, person: e.target.value })} /></label>
          <label className="block text-sm text-soft">{t('workspace.waiting.expectedPlaceholder')}<textarea required className={fieldClass} value={editor.expected} onChange={e => setEditor({ ...editor, expected: e.target.value })} /></label>
          <label className="block text-sm text-soft">{t('waiting.requestDate')}<input required type="date" className={fieldClass} max={today} value={editor.requestDate} onChange={e => setEditor({ ...editor, requestDate: e.target.value })} /></label>
        </>}
        <label className="block text-sm text-soft">{t(editor.kind === 'follow' ? 'waiting.next' : 'waiting.followDate')}<input required type="date" className={fieldClass} min={editor.kind === 'follow' ? editor.activityDate : editor.requestDate} value={editor.followUpDate} onChange={e => setEditor({ ...editor, followUpDate: e.target.value })} /></label>
        <div className="flex gap-2"><Button type="submit" variant="primary">{t(busy ? 'waiting.saving' : 'common.save')}</Button><Button type="button" onClick={() => setEditor(null)}>{t('common.cancel')}</Button></div>
      </form>}
      {!shown.length ? <EmptyState mascot="happy" body={t('waiting.noMatch')} /> : <div className="space-y-2">
        {shown.map(item => {
          const overdue = item.status === 'pending' && item.followUpDate < today
          return <article key={item.id} className={`space-y-2 rounded-xl border p-3 ${overdue ? 'border-honey/35 bg-honey-soft/40' : 'border-line bg-surface'}`}>
            <div className="flex flex-wrap items-center gap-2"><span className="font-medium text-ink">{item.personOrOrganization}</span><Badge tone={item.status === 'received' ? 'green' : overdue ? 'amber' : 'blue'}>{t(item.status === 'received' ? 'waitingItem.received' : overdue ? 'waitingPage.overdueBadge' : 'waitingItem.pending')}</Badge></div>
            <p className="break-words text-sm text-soft">{item.expectedDescription}</p>
            <div className="space-y-1 text-xs text-soft"><p>{t('common.requested', { date: item.requestDate })} · {t('common.followUp', { date: item.followUpDate })}</p>{item.lastFollowUpDate && <p>{t('waiting.last', { date: item.lastFollowUpDate })}</p>}<Link className="text-clay hover:underline" to={`/commitments/${item.commitmentId}`}>{names.get(item.commitmentId)}</Link></div>
            <div className="flex flex-wrap gap-2">
              <Button size="sm" onClick={() => open('edit', item)}>{t('waiting.edit')}</Button>
              {item.status === 'pending' && <><Button size="sm" onClick={() => open('follow', item)}>{t('waiting.log')}</Button><Button size="sm" variant="success" onClick={() => void mutate(() => sendAPI(new MarkWaitingReceivedAPI(item.id)), t('waitingPage.noticeReceived'))}>{t('workspace.waiting.markReceived')}</Button></>}
            </div>
          </article>
        })}
      </div>}
    </fieldset>
  </div>
}
