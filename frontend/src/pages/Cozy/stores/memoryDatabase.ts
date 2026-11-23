import type {Memory} from '../objects/Memory'
import type {Workspace} from '@/system/api/workspace'
import {getWorkspace} from '@/system/api/workspace'
/** Blobs stay in origin-owned IndexedDB, partitioned from sample content. No network boundary. */
async function open(workspace:Workspace):Promise<IDBDatabase>{
 if(workspace==='anonymous'||workspace!==getWorkspace())throw new Error('Sign in again')
 return new Promise((resolve,reject)=>{
  const request=indexedDB.open('threadkeeper-cozy-'+workspace,1)
  request.onupgradeneeded=()=>request.result.createObjectStore('memories',{keyPath:'id'})
  request.onsuccess=()=>{const db=request.result;db.onversionchange=()=>db.close();resolve(db)}
  request.onerror=()=>reject(request.error)
  request.onblocked=()=>reject(new Error('Storage blocked by another tab'))
 })
}
export async function readMemories(workspace:Workspace):Promise<Memory[]>{
 const db=await open(workspace)
 return new Promise((resolve,reject)=>{
  const transaction=db.transaction('memories','readonly'),request=transaction.objectStore('memories').getAll()
  transaction.oncomplete=()=>{db.close();resolve(request.result as Memory[])}
  transaction.onerror=()=>{db.close();reject(transaction.error)}
  transaction.onabort=()=>{db.close();reject(transaction.error)}
 })
}
export async function writeMemories(workspace:Workspace,save:readonly Memory[],remove:readonly string[]=[]):Promise<void>{
 const db=await open(workspace)
 return new Promise((resolve,reject)=>{
  const transaction=db.transaction('memories','readwrite'),store=transaction.objectStore('memories')
  transaction.oncomplete=()=>{db.close();resolve()}
  transaction.onerror=()=>{db.close();reject(transaction.error)}
  transaction.onabort=()=>{db.close();reject(transaction.error)}
  // A synchronous clone/quota failure must abort earlier puts in the same batch.
  try{save.forEach(item=>store.put(item));remove.forEach(id=>store.delete(id))}
  catch(error){transaction.abort();db.close();reject(error)}
 })
}
