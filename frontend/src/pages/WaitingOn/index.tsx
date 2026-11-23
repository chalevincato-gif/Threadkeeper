import { useCallback, useEffect, useState } from 'react'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import { ListWaitingItemsAPI } from '@/apis/commitments/ListWaitingItemsAPI'
import { Button } from '@/components/ui/Button'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { Notice } from '@/components/ui/Notice'
import { WaitingItems } from './components/WaitingItems'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { WaitingItemRecord } from '@/objects/commitments/WaitingItemRecord'

export default function WaitingOn() {
  const { t, language } = useI18n()
  const [data, setData] = useState<{ items: WaitingItemRecord[]; commitments: CommitmentRecord[] } | null>(null)
  const [loading, setLoading] = useState(true)
  const [failed, setFailed] = useState(false)
  const load = useCallback(async () => {
    const [waiting, list] = await Promise.all([sendAPI(new ListWaitingItemsAPI(false)), sendAPI(new ListCommitmentsAPI(''))])
    setData({ items: waiting.waitingItems, commitments: list.commitments.map(v => v.commitment) })
  }, [])
  const initialLoad = useCallback(async () => {
    setLoading(true); setFailed(false)
    try { await load() } catch { setFailed(true) } finally { setLoading(false) }
  }, [load])
  useEffect(() => {
    let active = true
    void load().catch(() => { if (active) setFailed(true) }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [load])
  return <div className="space-y-5">
    <header className="flex flex-wrap items-end justify-between gap-3 border-b border-line/70 pb-5">
      <div>
        <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language === 'zh' ? '等待与跟进' : 'Waiting and follow-up'}</p>
        <h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('waitingPage.title')}</h1>
        <p className="cozy-hand mt-1.5 text-sm text-soft">{t('waiting.subtitle')}</p>
      </div>
    </header>
    {loading ? <div className="flex items-center gap-3 rounded-2xl border border-dashed border-line bg-surface px-5 py-8 text-sm text-soft"><Mascot mood="sleepy" className="h-12 w-12 shrink-0" />{t('common.loading')}</div> : failed ? <>
      <Notice tone="error">{t('err.loadWaiting')}</Notice><Button onClick={() => void initialLoad()}>{t('waiting.retry')}</Button>
    </> : data && <WaitingItems items={data.items} commitments={data.commitments} onChanged={load} />}
  </div>
}
