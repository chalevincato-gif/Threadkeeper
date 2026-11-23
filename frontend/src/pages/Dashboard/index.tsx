import { Link } from 'react-router-dom'
import {useTheme} from '@/system/preferences/useTheme'
import {roomScenes} from '@/pages/Cozy/objects/roomScenes'
import { useI18n } from '@/system/i18n/useI18n'
import { useDailyPlan } from '@/pages/Today/hooks/useDailyPlan'
import { useRecommendation } from './hooks/useRecommendation'
import { RecommendationPanel } from './components/RecommendationPanel'
import { DailyOverview } from './components/DailyOverview'
import { datePlus, localParts } from '@/pages/Schedule/functions/time'
import { Button } from '@/components/ui/Button'
import { preferredSemester, elapsedPercent, semesterStatus } from '@/pages/Semester/functions/semester'
import { useSemesterJourney } from '@/pages/Semester/hooks/useSemesterJourney'
import { useHomeRewards } from './hooks/useHomeRewards'

function duration(minutes: number, zh: boolean) {
  const rounded = Math.round(minutes)
  if (rounded <= 0) return zh ? '0 分钟' : '0m'
  if (rounded < 60) return zh ? `${rounded} 分钟` : `${rounded}m`
  return `${(minutes / 60).toFixed(1).replace(/\.0$/, '')}h`
}

function weekOf(date: string, start: string) {
  return Math.floor((Date.parse(`${date}T00:00:00Z`) - Date.parse(`${start}T00:00:00Z`)) / (7 * 86_400_000)) + 1
}

export default function Dashboard() {
  const { language } = useI18n(), zh = language === 'zh', {theme}=useTheme(), scene=roomScenes[theme]
  const page = useDailyPlan(), recommendation = useRecommendation()
  const hour = Number(localParts(page.now, page.zone).slice(11, 13))
  const greeting = zh ? (hour < 12 ? '早上好' : hour < 18 ? '下午好' : '晚上好') : (hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening')
  const date = new Intl.DateTimeFormat(zh ? 'zh-CN' : 'en-GB', { dateStyle: 'full', timeZone: page.zone }).format(new Date(page.now))
  const focusWeek = {data:page.state.status==='ready'?page.state.data.focusReview:null}
  const semester = useSemesterJourney(true)
  const rewardState = useHomeRewards(), rewards = rewardState.summary

  const days = focusWeek.data?.days ?? []
  const todayEntry = days.find(day => day.date === page.today)
  const recordedDays=days.filter(day=>day.focusMinutes>0).length
  const semesterData=semester.state.kind==='ready'?semester.state.data:null
  const preferred=semesterData?preferredSemester(semesterData.semesters,page.today):undefined
  const activeSemester=preferred&&!preferred.archived?preferred:undefined
  const semesterToday=activeSemester?localParts(page.now,activeSemester.zoneId).slice(0,10):page.today
  const semesterPercent=activeSemester?elapsedPercent(activeSemester,semesterToday):null
  const totalWeeks=activeSemester?Math.ceil(((Date.parse(activeSemester.endDate+'T00:00:00Z')-Date.parse(activeSemester.startDate+'T00:00:00Z'))/86400000+1)/7):0
  const currentWeek=activeSemester?Math.max(1,Math.min(totalWeeks,weekOf(semesterToday,activeSemester.startDate))):0
  const status=activeSemester?semesterStatus(activeSemester,semesterToday):null
  return <div className="space-y-6">
    <header className="home-greeting relative isolate overflow-hidden rounded-[1.75rem] bg-surface shadow-[var(--tk-shadow)]">
      <img src={scene.small} width={640} height={427} alt="" aria-hidden="true" className="absolute inset-y-0 right-0 h-full w-[53%] object-cover"/>
      <div className="home-greeting-shade pointer-events-none absolute inset-0"/>
      <div className="relative max-w-[75%] px-5 py-7 sm:max-w-[62%] sm:px-8 sm:py-9">
        <p className="text-[10px] uppercase tracking-[.16em] text-soft">{date}</p>
        <h1 id="home-greeting" className="mt-3 font-display text-3xl leading-tight sm:text-4xl">{greeting}<span className="text-clay">.</span></h1>
        <p className="mt-3 max-w-sm text-sm leading-relaxed text-soft">{zh?'把今天的线索，慢慢理清。下一件重要的事，就从这里开始。':'A little clarity for the day ahead. Find the next important thing, and begin there.'}</p>
        <div className="mt-5 flex flex-wrap gap-2"><Link to="/today" className="rounded-full bg-clay px-4 py-2 text-xs font-medium text-on-accent">{zh?'安排今天':'Plan today'}</Link><Link to="/schedule" className="rounded-full border border-line bg-surface/90 px-4 py-2 text-xs">{zh?'查看课表':'View timetable'}</Link></div>
      </div>
    </header>

    <RecommendationPanel page={recommendation} />

    <section aria-label={zh ? '你的节奏' : 'Your rhythm'} className="grid gap-3 sm:grid-cols-3">
      <Link to="/review" className="group rounded-2xl border border-line bg-surface p-4 transition hover:-translate-y-0.5 hover:border-clay/40">
        <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh ? '有专注记录的日期' : 'Recorded study days'}</p>
        <p className="mt-1 font-display text-3xl text-clay">{focusWeek.data?recordedDays:'—'}<span className="ml-1 text-sm font-normal text-soft">{zh ? '天' : recordedDays === 1 ? 'day' : 'days'}</span></p>
        <p className="mt-1 text-[11px] leading-relaxed text-soft">{zh?'最近7天内的专注记录。':'Days with recorded focus in the last week.'}</p>
      </Link>
      <Link to="/review" className="group rounded-2xl border border-line bg-surface p-4 transition hover:-translate-y-0.5 hover:border-sage/40">
        <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh ? '近 7 天专注' : 'Focus, last 7 days'}</p>
        <p className="mt-1 font-display text-3xl text-sage">{focusWeek.data ? duration(focusWeek.data.totalMinutes, zh) : '—'}</p>
        <p className="mt-1 text-[11px] leading-relaxed text-soft">{focusWeek.data ? (zh ? `${focusWeek.data.sessionCount} 次学习记录` : `${focusWeek.data.sessionCount} ${focusWeek.data.sessionCount===1?'session':'sessions'}`) : page.state.status==='error' ? (zh?'学习记录暂时不可用。':'Study records are unavailable.') : (zh ? '正在读取学习记录…' : 'Reading study records…')}</p>
        {todayEntry && <p className="mt-1 text-[11px] text-soft">{zh ? `今天 ${Math.round(todayEntry.focusMinutes)} 分钟` : `${Math.round(todayEntry.focusMinutes)} min today`}</p>}
      </Link>
      <Link to="/commitments" className="rounded-2xl border border-line bg-surface p-4 transition hover:border-clay/40">
        <p className="text-[11px] font-semibold uppercase tracking-[.14em] text-soft">{zh?'未来 7 天的截止任务':'Deadlines, next 7 days'}</p>
        <p className="mt-1 font-display text-3xl text-clay">{page.state.status==='ready'?page.state.data.tasks.filter(({commitment:c})=>!['completed','cancelled'].includes(c.status)&&c.deadline&&c.deadline>=page.today&&c.deadline<=datePlus(page.today,6)).length:'—'}</p>
        <p className="mt-1 text-xs text-soft">{zh?'查看优先级、预计用时和下一步。':'Review priorities, estimates and next actions.'}</p>
      </Link>
    </section>

    {page.state.status === 'loading' && <p role="status" className="text-sm text-soft">{zh ? '正在整理今天的安排…' : 'Gathering your day…'}</p>}
    {page.state.status === 'error' && <div role="alert" className="flex items-center gap-3 text-sm">{zh ? '无法加载今日概览。' : 'Could not load today’s overview.'} <Button onClick={page.reload}>{zh ? '重试' : 'Retry'}</Button></div>}
    <DailyOverview page={page} />

    <div className="grid gap-4">
      <section aria-labelledby="semester-heading" className="rounded-2xl border border-line bg-surface p-5 ">
        <div className="flex flex-wrap items-end justify-between gap-2">
          <div>
            <p className="text-[11px] font-semibold uppercase tracking-[.16em] text-soft">{zh ? '学期时间进度' : 'Semester time elapsed'}</p>
            <h2 id="semester-heading" className="font-display text-xl">{activeSemester?.name ?? (semester.state.kind==='loading' ? (zh?'正在读取学期…':'Reading semester…') : semester.state.kind==='error' ? (zh?'学期暂时不可用':'Semester unavailable') : (zh ? '还没有学期' : 'No semester yet'))}</h2>
          </div>
          <Link to="/semester" className="text-xs text-clay underline underline-offset-4">{zh ? '学期旅程 →' : 'Semester journey →'}</Link>
        </div>
        {activeSemester && semesterPercent !== null
          ? <div className="mt-4 space-y-2">
              <div className="flex items-end justify-between"><span className="font-display text-2xl">{semesterPercent}%</span><span className="text-[11px] text-soft">{status==='upcoming' ? (zh?'尚未开始':'Not started') : status==='completed' ? (zh?'学期已结束':'Semester ended') : (zh ? `第 ${currentWeek} 周 / 共 ${totalWeeks} 周` : `Week ${currentWeek} of ${totalWeeks}`)}</span></div>
              <div className="h-2 overflow-hidden rounded-full bg-muted"><div className="h-full rounded-full bg-[linear-gradient(90deg,var(--tk-sage),var(--tk-clay))]" style={{ width: `${semesterPercent}%` }} /></div>
              <p className="text-[11px] text-soft">{activeSemester.startDate} → {activeSemester.endDate}</p>
            </div>
          : semester.state.kind === 'error'
            ? <p className="mt-3 text-sm text-soft">{zh ? '暂时无法读取学期数据。' : 'Semester data is temporarily unavailable.'}</p>
            : semester.state.kind === 'ready'
              ? <p className="mt-3 text-sm text-soft">{zh ? '创建学期后，这里会显示真实的进度。' : 'Add a semester to see real progress here.'} <Link to="/semester" className="text-clay underline">{zh ? '去设置' : 'Set it up'}</Link></p>
              : <p className="mt-3 text-sm text-soft">{zh ? '正在读取学期…' : 'Reading semester…'}</p>}
      </section>


    </div>

    <nav aria-label={zh?'更多学习工具':'More study tools'} className="flex flex-wrap gap-x-5 gap-y-3 border-t border-line pt-4 text-sm">
      <Link to="/insights" className="text-clay underline underline-offset-4">{zh?'学习洞察':'Study insights'}</Link>
      <Link to="/rescue" className="text-clay underline underline-offset-4">{zh?'计划有变？调整计划':'Plans changed? Open Rescue Mode'}</Link>
      <Link to="/waiting" className="text-clay underline underline-offset-4">{zh?'等待与跟进':'Waiting & follow-ups'}</Link>
      <Link to="/rewards" className="text-soft">{zh?'奖励':'Rewards'} {rewards?rewards.earned+'/'+rewards.total:rewardState.error?(zh?'暂时不可用':'Unavailable'):'…'}</Link>
      <Link to="/cozy" className="text-soft">{zh?'温暖角落 · 短暂休息':'Cozy Corner · Take a pause'}</Link>
    </nav>
  </div>
}
