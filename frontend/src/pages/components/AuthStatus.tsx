import {useEffect,useState} from 'react'
import {loadSession,logout,revokeAll} from '@/system/api/authSession'
import {useI18n} from '@/system/i18n/useI18n'
export function AuthStatus(){
 const {language}=useI18n(),zh=language==='zh'
 const [state,setState]=useState<'loading'|'anonymous'|'signed-in'|'error'>('loading')
 const [busy,setBusy]=useState(false)
 useEffect(()=>{let active=true;void loadSession({reuseRecent:true}).then(s=>{if(active)setState(s?'signed-in':'anonymous')},()=>{if(active)setState('error')});return()=>{active=false}},[])
 const leave=async(all=false)=>{setBusy(true);try{if(all)await revokeAll();else await logout();window.location.assign('/')}catch{setState('error');setBusy(false)}}
 return <div className="flex flex-wrap items-center justify-between gap-3 border-b border-line bg-surface px-4 py-3 text-sm">
  <p>{zh?'Threadkeeper 账户 · 你的计划仅对你可见。':'Threadkeeper account · Your plans are private to you.'}</p>
  {state==='signed-in'?<div className="flex gap-2"><button disabled={busy} onClick={()=>void leave()} className="rounded-lg border border-line px-3 py-2">{zh?'退出登录':'Sign out'}</button><button disabled={busy} onClick={()=>void leave(true)} className="rounded-lg border border-line px-3 py-2">{zh?'退出所有设备':'Sign out all devices'}</button></div>:state==='loading'?<span role="status">{zh?'正在检查登录状态…':'Checking session…'}</span>:<a className="rounded-lg border border-line px-3 py-2" href="/auth/login">{zh?'登录 / 注册':'Sign in / Register'}</a>}
  {state==='error'&&<p role="alert">{zh?'认证服务暂不可用，请稍后重试。':'Authentication is unavailable. Please retry later.'}</p>}
 </div>
}
