import { Link } from 'react-router-dom'
import { useI18n } from '@/system/i18n/useI18n'
import { Icon } from '@/components/ui/Icon'
import type { IconName } from '@/components/ui/Icon'

export function GuideSteps({compact=false}:{compact?:boolean}) {
  const {language,t}=useI18n(), zh=language==='zh'
  const sections:{icon:IconName;title:string;steps:string[];to:string;action:string}[]=zh?[
    {icon:'plus',title:'从一个任务开始',steps:['点击「快速添加」，写下要做的事。','选择截止日期、优先级和预计用时。','需要更多细节？展开「更多选项」。'],to:'/inbox',action:'添加第一个任务'},
    {icon:'sun',title:'安排今天',steps:['首页推荐一个适合空闲时间的任务。','建议考虑截止日期、优先级和需要先完成的任务。','点击「开始学习」，随时暂停；刷新页面也能继续。'],to:'/today',action:'看看今天'},
    {icon:'calendar',title:'把课表放进日历',steps:['在日、周、月视图间切换，点击「今天」返回。','点击空白时段添加课程或预约；重复课程选择「每周」。','点击活动可编辑整个系列，或只改期、取消某一次，也能恢复。'],to:'/schedule',action:'打开日历'},
    {icon:'chart',title:'每周回头看看',steps:['查看实际记录的学习时间和每天的分布。','任务完成后，对比预计与实际用时。','关注未完成的任务，给下一周留出空间。'],to:'/review',action:'每周回顾'},
  ]:[
    {icon:'plus',title:'Start with one task',steps:['Use Quick Add to write down what you need to do.','Choose a due date, priority and an estimated time.','Need more detail? Open More options.'],to:'/inbox',action:'Add your first task'},
    {icon:'sun',title:'Find your daily rhythm',steps:['Home suggests one task that fits your next free period.','Suggestions consider deadlines, priorities and what must finish first.','Start focus, pause when needed, and resume even after a refresh.'],to:'/today',action:'See your day'},
    {icon:'calendar',title:'Add your university timetable',steps:['Switch Day, Week or Month. Today brings you back.','Click an empty time to add a class or appointment. Choose Weekly for a repeating class.','Select an event to edit the series, or reschedule or cancel one occurrence. Restore it any time.'],to:'/schedule',action:'Open your calendar'},
    {icon:'chart',title:'Make a little time to reflect',steps:['See recorded study time and your daily focus pattern.','Compare estimates and time spent on completed tasks.','Bring unfinished work into next week with a clearer plan.'],to:'/review',action:'Weekly Review'},
  ]
  return <div className="space-y-6"><p className="text-sm leading-relaxed text-soft">{t('identity.guide')}</p><div className={`grid gap-6 ${compact?'sm:grid-cols-2':'lg:grid-cols-2'}`}>{sections.map(section=><section key={section.title} className="min-w-0"><div className="mb-3 flex items-center gap-2"><span className="rounded-lg bg-clay-soft p-2 text-clay"><Icon name={section.icon} className="h-4 w-4"/></span><h3 className="font-semibold">{section.title}</h3></div><ol className="space-y-2 pl-5 text-sm leading-relaxed text-soft">{section.steps.map(step=><li key={step} className="list-decimal pl-1">{step}</li>)}</ol><Link to={section.to} className="mt-3 inline-block text-sm font-medium text-clay">{section.action} →</Link></section>)}</div><details className="rounded-xl border border-dashed border-line p-4"><summary className="cursor-pointer text-sm font-medium">{t('identity.example')}</summary><p className="mt-3 text-xs text-soft">{t('identity.exampleHint')}</p><ul className="mt-3 space-y-2 text-sm"><li>{t('identity.exampleClass')}</li><li>{t('identity.exampleTask')}</li><li>{t('identity.exampleWaiting')}</li></ul></details></div>
}
export function ConceptCards() {
  const {language}=useI18n(), zh=language==='zh'
  return <div className="space-y-3"><h3 className="font-semibold">{zh?"事情变复杂时":"When plans get complicated"}</h3><p className="text-sm leading-relaxed text-soft">{zh?'在任务详情里展开「更多选项」，设置需要先完成的任务、查看风险和等待中的回复。备用计划里保留 Plan B 和 Plan C，原计划行不通时也有下一步。':'Task details include More options for prerequisites, risks and replies you’re waiting for. Keep a Plan B and Plan C in Backup plans so you have a next step when plans change.'}</p><Link to="/settings?tab=preferences" className="inline-block text-sm font-medium text-clay">{zh?"设置语言、主题、工作时段、时区与学习时长 →":"Set language, theme, working hours, timezone & focus duration →"}</Link></div>
}
