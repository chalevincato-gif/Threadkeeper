import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/Button'
import { EmptyState } from '@/components/ui/EmptyState'
import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { Notice } from '@/components/ui/Notice'
import { useI18n } from '@/system/i18n/useI18n'
import { filters } from './functions/filters'
import { useCommitments } from './hooks/useCommitments'
import { CommitmentList } from './components/CommitmentList'
export default function Commitments() {
 const {t,language}=useI18n()
 const page=useCommitments()
 const {keyword,setKeyword,items,filter,setFilter,loading,error,notice,load,counts,visible}=page

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-4 border-b border-line/70 pb-5">
        <div className="min-w-0">
          <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{language==='zh'?'承诺与任务':'Your commitments'}</p>
          <h1 className="font-display text-2xl tracking-tight sm:text-3xl">{t('commitments.title')}</h1>
          <p className="cozy-hand mt-1.5 text-sm text-soft">{t('commitments.subtitle', { count: items.length })}</p>
        </div>
        <Link to="/inbox">
          <Button variant="primary">{t('commitments.new')}</Button>
        </Link>
      </header>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div role="group" aria-label={language==='zh'?'筛选任务':'Filter tasks'} className="flex flex-wrap items-center gap-2">
          {filters.map((item) => (
            <button
              key={item.id}
              onClick={() => setFilter(item.id)}
              aria-pressed={filter === item.id}
              className={`rounded-full border px-3 py-1.5 text-xs font-medium transition-colors ${
                filter === item.id
                  ? 'border-clay/40 bg-clay-soft text-clay'
                  : 'border-line bg-surface text-soft hover:border-clay/30 hover:text-ink'
              }`}
            >
              {language==='zh'?({all:'全部',today:'今天',upcoming:'即将到期',completed:'已完成'}[item.id]):item.label}
              <span className={`ml-1.5 rounded-full px-1.5 py-0.5 text-[10px] ${filter===item.id?'bg-clay/15':'bg-muted'}`}>{counts[item.id]}</span>
            </button>
          ))}
        </div>
        <div className="flex w-full gap-2 sm:w-auto">
          <input
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter') void load(keyword)
            }}
            aria-label={t('commitments.searchPlaceholder')}
            placeholder={t('commitments.searchPlaceholder')}
            className="w-full rounded-xl border border-line bg-surface px-3 py-2 text-sm text-ink transition-colors focus:border-clay focus:outline-none focus:ring-2 focus:ring-clay/20 sm:w-64"
          />
          <Button onClick={() => void load(keyword, true)}>{t('common.search')}</Button>
        </div>
      </div>

      {error && <Notice tone="error">{error}</Notice>}
      {notice && <Notice tone="success">{notice}</Notice>}



      {loading ? (
        <div className="flex items-center gap-3 rounded-2xl border border-dashed border-line bg-surface px-5 py-8 text-sm text-soft">
          <Mascot mood="sleepy" className="h-12 w-12 shrink-0" />
          {t('common.loading')}
        </div>
      ) : items.length === 0 ? (
        <EmptyState mascot="calm" title={t('commitments.empty')} body={t('inbox.help')} />
      ) : visible.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-line bg-surface px-6 py-10 text-center">
          <Mascot mood="curious" className="mx-auto h-14 w-14" />
          <p className="mt-3 text-sm text-soft">{t('common.filterEmpty')}</p>
          <button onClick={() => setFilter('all')} className="mt-3 text-xs text-clay underline underline-offset-4">
            {language==='zh'?'查看全部任务':'Show all tasks'}
          </button>
        </div>
      ) : (
        <CommitmentList page={page}/>
      )}
    </div>
  )
}
