import {test} from 'node:test'
import assert from 'node:assert/strict'
import {accountId,accountSignal,setAccount} from '../src/system/api/accountScope.ts'
import {loadSession,logout,revokeAll,invalidateSession} from '../src/system/api/authSession.ts'
const alice='00000000-0000-0000-0000-0000000000a1',bob='00000000-0000-0000-0000-0000000000b1'
const session=userId=>({authenticated:true,userId,csrfToken:'a'.repeat(43),applicationAccess:'owner-isolated'})
test('restoration coalesces requests and uses same-origin no-store credentials',async()=>{
 let calls=0
 globalThis.fetch=async(path,options)=>{calls++;assert.equal(path,'/auth/session');assert.equal(options.credentials,'same-origin');assert.equal(options.cache,'no-store');return Response.json(session(alice))}
 const [a,b]=await Promise.all([loadSession(),loadSession()]);assert.equal(calls,1);assert.equal(a.userId,b.userId);assert.equal(accountId(),alice)
})
test('account change aborts old requests and scopes subsequent state',async()=>{
 const old=accountSignal();globalThis.fetch=async()=>Response.json(session(bob));await loadSession();assert.equal(old.aborted,true);assert.equal(accountId(),bob)
})
test('recent CSRF can be reused for API requests while explicit checks still validate',async()=>{
 let calls=0
 globalThis.fetch=async()=>{calls++;return calls===1?Response.json(session(alice)):new Response(null,{status:503})}
 await loadSession()
 assert.equal((await loadSession({reuseRecent:true})).userId,alice)
 assert.equal(calls,1)
 await assert.rejects(loadSession(),/Authentication unavailable/)
 assert.equal(accountId(),alice)
 await assert.rejects(loadSession({reuseRecent:true}))
 assert.equal(calls,3)
 invalidateSession()
 globalThis.fetch=async()=>{calls++;return new Response(null,{status:401})}
 assert.equal(await loadSession({reuseRecent:true}),null)
 assert.equal(calls,4)
})
test('expired sessions remove account state',async()=>{globalThis.fetch=async()=>new Response('',{status:401});assert.equal(await loadSession(),null);assert.equal(accountId(),null)})
test('logout sends CSRF and clears browser identity only after server revocation',async()=>{
 const paths=[];globalThis.fetch=async(path,options)=>{paths.push(path);if(path==='/auth/session')return Response.json(session(alice));assert.equal(options.method,'POST');assert.equal(options.headers['X-CSRF-Token'],'a'.repeat(43));return new Response(null,{status:204})}
 await logout();assert.deepEqual(paths,['/auth/session','/auth/logout']);assert.equal(accountId(),null)
})
test('all-device revocation uses the protected endpoint',async()=>{globalThis.fetch=async(path,options)=>{if(path==='/auth/session')return Response.json(session(bob));assert.equal(path,'/auth/revoke-all');assert.equal(options.headers['X-CSRF-Token'],'a'.repeat(43));return new Response(null,{status:204})};await revokeAll();assert.equal(accountId(),null)})
test('a late session response cannot restore identity after logout/invalidation',async()=>{
 let release;globalThis.fetch=()=>new Promise(resolve=>{release=resolve});const pending=loadSession();invalidateSession();release(Response.json(session(alice)));assert.equal(await pending,null);assert.equal(accountId(),null)
})
test('malformed session responses never select an account',async()=>{globalThis.fetch=async()=>Response.json({...session(alice),csrfToken:'invalid'});await assert.rejects(loadSession());assert.equal(accountId(),null)})
test('state cleanup affects only the signed-out account namespace',()=>{
 const removed=[],databases=[];globalThis.sessionStorage={removeItem:key=>removed.push(key)};globalThis.indexedDB={deleteDatabase:name=>databases.push(name)}
 setAccount(alice);setAccount(bob);assert.deepEqual(removed,['threadkeeper.rescue.pending.'+alice,'threadkeeper.rescue.pending.sample-'+alice]);assert.deepEqual(databases,['threadkeeper-cozy-'+alice,'threadkeeper-cozy-sample-'+alice]);setAccount(null)
})
