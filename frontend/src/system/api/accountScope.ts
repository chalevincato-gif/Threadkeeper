let account: string | null=null
let requests=new AbortController()
export function accountId(){return account}
export function accountSignal(){return requests.signal}
export function setAccount(id: string | null){
 if(id===account)return
 const previous=account
 requests.abort();requests=new AbortController();account=id
 if(previous){
  try{sessionStorage.removeItem('threadkeeper.rescue.pending.'+previous)}catch{/* optional storage */}
  try{sessionStorage.removeItem('threadkeeper.rescue.pending.sample-'+previous)}catch{/* optional storage */}
  if(typeof indexedDB!=='undefined')indexedDB.deleteDatabase('threadkeeper-cozy-'+previous)
  if(typeof indexedDB!=='undefined')indexedDB.deleteDatabase('threadkeeper-cozy-sample-'+previous)
 }
 if(typeof window!=='undefined')window.dispatchEvent(new Event('threadkeeper-auth'))
}
