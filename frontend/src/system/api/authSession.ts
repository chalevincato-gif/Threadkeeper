import {accountId,setAccount} from './accountScope.ts'
export interface AuthSession { authenticated: true; userId: string; csrfToken: string; applicationAccess: string }
let inFlight: Promise<AuthSession|null> | null=null
let generation=0
const channel=typeof window!=='undefined'&&typeof BroadcastChannel!=='undefined'?new BroadcastChannel('threadkeeper.auth'):null
channel?.addEventListener('message',event=>{if(event.data?.userId!==accountId()){generation+=1;inFlight=null;setAccount(null);window.dispatchEvent(new Event('threadkeeper-auth-refresh'))}})
export function invalidateSession(){generation+=1;inFlight=null;setAccount(null);channel?.postMessage({userId:null});if(typeof window!=='undefined')window.dispatchEvent(new Event('threadkeeper-auth-refresh'))}
export async function loadSession(): Promise<AuthSession | null> {
  if(inFlight)return inFlight
  const version=generation
  inFlight=(async()=>{
   const response=await fetch('/auth/session',{credentials:'same-origin',cache:'no-store',redirect:'error',signal:AbortSignal.timeout(10000)})
   if(version!==generation)return null
   if(response.status===401){setAccount(null);channel?.postMessage({userId:null});return null}
   if(!response.ok)throw new Error('Authentication unavailable')
   const session=await response.json() as AuthSession
   if(version!==generation)return null
   if(session.authenticated!==true || !/^[0-9a-f-]{36}$/i.test(session.userId) || !/^[A-Za-z0-9_-]{43}$/.test(session.csrfToken))throw new Error('Invalid session response')
   setAccount(session.userId);channel?.postMessage({userId:session.userId});return session
  })().finally(()=>{if(version===generation)inFlight=null})
  return inFlight
}
export async function logout(): Promise<void> {
  const session=await loadSession()
  if(!session){invalidateSession();return}
  const response=await fetch('/auth/logout',{method:'POST',credentials:'same-origin',redirect:'error',headers:{'X-CSRF-Token':session.csrfToken},signal:AbortSignal.timeout(10000)})
  if(!response.ok)throw new Error('Logout failed')
  invalidateSession()
}
export async function revokeAll(){
 const session=await loadSession()
 if(!session){invalidateSession();return}
 const response=await fetch('/auth/revoke-all',{method:'POST',credentials:'same-origin',redirect:'error',headers:{'X-CSRF-Token':session.csrfToken},signal:AbortSignal.timeout(10000)})
 if(!response.ok)throw new Error('Session revocation failed')
 invalidateSession()
}
