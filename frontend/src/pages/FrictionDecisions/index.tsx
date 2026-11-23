import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import { ListFrictionAPI } from '@/apis/insights/ListFrictionAPI'
import { ListWhatIfComparisonsAPI } from '@/apis/focus/ListWhatIfComparisonsAPI'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { sendAPI } from '@/system/api/sendAPI'
import { useI18n } from '@/system/i18n/useI18n'
import { FrictionPanel } from '@/pages/FrictionDecisions/components/FrictionPanel'
import { WhatIfPanel } from '@/pages/FrictionDecisions/components/WhatIfPanel'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
import type { FrictionObstacleRecord } from '@/objects/insights/FrictionObstacleRecord'
import type { WhatIfEvaluation } from '@/objects/focus/apiTypes/WhatIfEvaluation'

type PageState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | {
      status: 'ready'
      obstacles: FrictionObstacleRecord[]
      comparisons: WhatIfEvaluation[]
      commitments: CommitmentRecord[]
    }

export default function FrictionDecisions() {
  const { t, language } = useI18n()
  const [state, setState] = useState<PageState>({ status: 'loading' })

  const load = useCallback(async () => {
    try {
      const [friction, whatIf, list] = await Promise.all([
        sendAPI(new ListFrictionAPI(null)),
        sendAPI(new ListWhatIfComparisonsAPI()),
        sendAPI(new ListCommitmentsAPI('')),
      ])
      setState({
        status: 'ready',
        obstacles: friction.obstacles,
        comparisons: whatIf.comparisons,
        commitments: list.commitments.map((view) => view.commitment),
      })
    } catch {
      setState({ status: 'error', message: t('err.loadDecisions') })
    }
  }, [t])

  useEffect(() => {
    void load()
  }, [load])

  if (state.status === 'loading') return <div className="text-soft">{t('common.loading')}</div>
  if (state.status === 'error')
    return (
      <div className="space-y-4">
        <header className="border-b border-line/70 pb-5"><p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language === 'zh' ? '选择与阻碍' : 'Decisions and friction'}</p><h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('decisions.title')}</h1></header>
        <Notice tone="error">{state.message}</Notice>
        <Button onClick={() => void load()}>{t('common.retry')}</Button>
      </div>
    )

  return (
    <div className="space-y-9">
      <header className="border-b border-line/70 pb-5"><p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language === 'zh' ? '选择与阻碍' : 'Decisions and friction'}</p><h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('decisions.title')}</h1><p className="mt-2 max-w-2xl text-sm leading-relaxed text-soft">{t('decisions.subtitle')}</p></header>

      <Link to="/rescue" className="inline-block rounded-xl border border-clay/40 px-4 py-2 text-sm text-clay">{language==='zh'?'模拟学习中断与恢复计划':'Simulate study disruptions in Rescue Mode'}</Link>
      <FrictionPanel obstacles={state.obstacles} commitments={state.commitments} onChanged={load} />
      <details><summary className="text-sm text-soft">{language==='zh'?"高级决策工具与历史记录":"Advanced decision tools & history"}</summary><div className="mt-4"><WhatIfPanel comparisons={state.comparisons} commitments={state.commitments} onChanged={load}/></div></details>
    </div>
  )
}
