import {accountId} from './accountScope.ts'
export type Workspace=string
export function getWorkspace():Workspace {return accountId()??'anonymous'}
export function workspacePath(path:string,_workspace:Workspace):string{return path}
export function selectWorkspace(_workspace:Workspace):never{throw new Error('Workspace switching is unavailable')}
