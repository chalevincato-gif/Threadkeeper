import {Fragment,useEffect,useState} from 'react'
import type {ReactNode} from 'react'
import {loadSession} from '@/system/api/authSession'
import {accountId} from '@/system/api/accountScope'
import {useI18n} from '@/system/i18n/useI18n'
import {Brand} from '@/components/ui/Brand'
export function AuthGate({children}:{children:ReactNode}){
 const {language}=useI18n(),zh=language==='zh'
 const [user,setUser]=useState<string|null>(null),[checking,setChecking]=useState(true),[error,setError]=useState(false)
 useEffect(()=>{
  let active=true
  const refresh=()=>{void loadSession().then(s=>{if(active){setUser(s?.userId??null);setChecking(false);setError(false)}},()=>{if(active){setUser(null);setChecking(false);setError(true)}})}
  const changed=()=>{if(active)setUser(accountId())}
  const restored=(event:PageTransitionEvent)=>{if(event.persisted){setUser(null);setChecking(true);refresh()}}
  refresh()
  window.addEventListener('threadkeeper-auth',changed);window.addEventListener('threadkeeper-auth-refresh',refresh);window.addEventListener('focus',refresh)
  window.addEventListener('pageshow',restored)
  const timer=window.setInterval(refresh,60000)
  return()=>{active=false;window.clearInterval(timer);window.removeEventListener('threadkeeper-auth',changed);window.removeEventListener('threadkeeper-auth-refresh',refresh);window.removeEventListener('focus',refresh);window.removeEventListener('pageshow',restored)}
 },[])
 if(user&&!error)return <Fragment key={user}>{children}</Fragment>
 return <main className="mx-auto mt-16 max-w-xl space-y-5 rounded-2xl border border-line bg-surface p-8"><Brand/><p role="status">{checking?(zh?'正在恢复登录状态…':'Restoring your session…'):error?(zh?'暂时无法连接认证服务，请刷新重试。':'Authentication is unavailable. Refresh to retry.'):(zh?'请登录以访问你的计划。登录已过期时，需要重新登录。':'Sign in to access your plans. Expired sessions require a new sign-in.')}</p>{!checking&&<a className="inline-block rounded-xl bg-clay px-4 py-2 text-on-accent" href="/auth/login">{zh?'登录 / 注册':'Sign in / Register'}</a>}</main>
}
