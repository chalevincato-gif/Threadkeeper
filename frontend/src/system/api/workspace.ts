import {accountId} from './accountScope.ts'
export type Workspace=string
type WorkspaceMode='personal'|'demo'
const key=(id:string)=>'threadkeeper.workspace.'+id

const selected=new Map<string, WorkspaceMode>()
export function getWorkspaceMode():WorkspaceMode {
 const id=accountId()
 if(!id)return 'personal'
 const cached=selected.get(id)
 if(cached)return cached
 let mode:WorkspaceMode='personal'
 try{if(sessionStorage.getItem(key(id))==='demo')mode='demo'}catch{/* optional storage */}
 selected.set(id,mode)
 return mode
}
export function getWorkspace():Workspace {
 const id=accountId()
 return id?(getWorkspaceMode()==='demo'?'sample-'+id:id):'anonymous'
}
export function workspacePath(path:string,workspace:WorkspaceMode):string {
 return workspace==='demo'?path.replace(/^\/api\//,'/demo-api/'):path
}
export function selectWorkspace(workspace:WorkspaceMode):void {
 const id=accountId()
 if(!id)throw new Error('Sign in again')
 sessionStorage.setItem(key(id),workspace)
 if(sessionStorage.getItem(key(id))!==workspace)throw new Error('Workspace selection was not retained')
 // A commitment detail URL belongs to one workspace only.
 window.location.assign(/^\/commitments\/[^/]+/.test(location.pathname)?'/':location.pathname+location.search)
}
