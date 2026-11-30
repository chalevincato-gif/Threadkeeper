import { NavLink, Link, Outlet } from 'react-router-dom'
import { Icon } from '@/components/ui/Icon'
import type { IconName } from '@/components/ui/Icon'
import { useI18n } from '@/system/i18n/useI18n'
import { useTheme } from '@/system/preferences/useTheme'
import type { MessageKey } from '@/system/i18n/messages'
import { Brand } from '@/components/ui/Brand'
import { themes } from '@/system/preferences/Theme'
import type { Theme } from '@/system/preferences/Theme'
import {AuthStatus} from './components/AuthStatus'
import {WorkspaceSwitcher} from './components/WorkspaceSwitcher'

const primary: {to:string;label:MessageKey;icon:IconName}[]=[
  {to:'/',label:'nav.dashboard',icon:'home'}, {to:'/today',label:'nav.today',icon:'sun'},
  {to:'/schedule',label:'nav.schedule',icon:'calendar'}, {to:'/commitments',label:'nav.commitments',icon:'list'},
  {to:'/review',label:'nav.review',icon:'chart'},
]
const secondary: {to:string;label:MessageKey;icon:IconName}[]=[
  {to:'/insights',label:'intelligence.title',icon:'chart'},
  {to:'/rescue',label:'rescue.title',icon:'spark'},
  {to:'/semester',label:'academic.title',icon:'book'},
  {to:'/waiting',label:'nav.waiting',icon:'clock'}, {to:'/decisions',label:'nav.decisions',icon:'scale'},
  {to:'/cozy',label:'cozy.title',icon:'moon'},
  {to:'/rewards',label:'rewards.title',icon:'spark'},
  {to:'/settings',label:'nav.settings',icon:'settings'},
]
export default function AppLayout() {
  const {t,language,setLanguage}=useI18n(), {theme,setTheme}=useTheme(), zh=language==='zh'
  const link=(item:typeof primary[number])=><NavLink key={item.to} to={item.to} end={item.to==='/'} onClick={e=>{if(window.matchMedia('(max-width:767px)').matches)e.currentTarget.closest('details')?.removeAttribute('open')}} className={({isActive})=>`flex items-center gap-3 rounded-lg border-l-2 px-3 py-2.5 text-sm transition-colors ${isActive?'border-clay bg-clay-soft font-semibold text-clay':'border-transparent text-soft hover:bg-muted hover:text-ink'}`}><Icon name={item.icon} className="h-4 w-4 shrink-0"/>{t(item.label)}</NavLink>
  const more=<details className="group relative"><summary className="cursor-pointer list-none rounded-xl px-3 py-3 text-sm text-soft hover:bg-muted">••• <span className="ml-3">{zh?"更多":"More"}</span></summary><div className="z-50 max-h-[75dvh] overflow-y-auto rounded-xl border-line bg-surface py-1 max-md:absolute max-md:right-0 max-md:top-full max-md:w-64 max-md:border max-md:p-2 max-md:shadow-xl"><p className="px-3 py-2 text-[10px] font-semibold uppercase tracking-wider text-soft">{t('identity.planning')}</p>{secondary.slice(0,5).map(link)}<div className="my-2 border-t border-line"/>{secondary.slice(5).map(link)}<Link to="/timeline" className="block px-3 py-2 text-xs text-soft hover:text-clay">{zh?"所有截止日期":"All deadlines"}</Link></div></details>
  return <div className="min-h-screen md:flex">
    <a href="#main-content" className="sr-only focus:not-sr-only focus:fixed focus:left-3 focus:top-3 focus:z-50 focus:bg-surface focus:p-3">{zh?"跳转到内容":"Skip to content"}</a>
    <aside className="app-sidebar sticky top-0 hidden h-screen w-64 shrink-0 flex-col overflow-y-auto border-r border-line/70 bg-surface px-4 py-6 md:flex">
      <Link to="/" className="mb-7 px-1" aria-label="Threadkeeper 线记"><Brand/></Link>
      <Link to="/inbox" className="mb-6 flex items-center justify-center gap-2 rounded-xl bg-clay px-4 py-2.5 text-sm font-semibold text-on-accent"><Icon name="plus" className="h-4 w-4"/>{zh?"快速添加":"Quick Add"}</Link>
      <nav aria-label={zh?"主要导航":"Primary navigation"} className="space-y-1">{primary.map(link)}</nav>
      <div className="mt-5 border-t border-line/70 pt-3">{more}</div>
      <div className="mt-auto pt-6"><p className="px-3 text-xs leading-relaxed text-soft">{t('app.tagline')}</p><div className="mt-4 flex gap-2"><button aria-label={zh?"切换语言":"Change language"} onClick={()=>setLanguage(zh?'en':'zh')} className="rounded-lg border border-line px-3 py-2 text-xs">{zh?'EN':'中文'}</button><select aria-label={t('theme.label')} value={theme} onChange={e=>setTheme(e.target.value as Theme)} className="min-w-0 flex-1 rounded-lg border border-line px-2 py-2 text-xs">{themes.map(mode=><option key={mode} value={mode}>{t(`theme.${mode}`)}</option>)}</select></div></div>
    </aside>
    <div className="min-w-0 flex-1 pb-20 md:pb-0">
      <AuthStatus/>
      <WorkspaceSwitcher/>
      <header className="flex flex-wrap items-center justify-between gap-2 border-b border-line bg-surface px-4 py-3 md:hidden"><Link to="/" aria-label="Threadkeeper 线记"><Brand compact/></Link><div className="flex items-center gap-1"><Link to="/inbox" aria-label={zh?'快速添加':'Quick Add'} className="rounded-lg bg-clay px-3 py-2 text-sm font-semibold text-on-accent">+</Link>{more}</div></header>
      <main id="main-content" tabIndex={-1} className="mx-auto w-full max-w-[1440px] px-4 py-6 sm:px-7 lg:px-10 lg:py-9"><Outlet/></main>
    </div>
    <nav aria-label={zh?"移动导航":"Mobile navigation"} className="fixed inset-x-0 bottom-0 z-40 grid grid-cols-5 border-t border-line bg-surface px-1 pb-[env(safe-area-inset-bottom)] md:hidden">{primary.map(item=><NavLink key={item.to} end={item.to==='/'} to={item.to} className={({isActive})=>`flex min-w-0 flex-col items-center gap-1 px-0.5 py-3 text-center text-[10px] ${isActive?'font-semibold text-clay':'text-soft'}`}><Icon name={item.icon} className="h-5 w-5"/><span>{t(item.label)}</span></NavLink>)}</nav>
  </div>
}
