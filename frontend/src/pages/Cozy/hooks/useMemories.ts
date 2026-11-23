import {useCallback,useEffect,useRef,useState} from 'react'
import {getWorkspace} from '@/system/api/workspace'
import type {Memory} from '../objects/Memory'
import {orderedMemories} from '../objects/Memory'
import {readMemories,writeMemories} from '../stores/memoryDatabase'
export function useMemories(){
 const workspace=getWorkspace(),[items,setItems]=useState<Memory[]>([]),[loading,setLoading]=useState(true),[error,setError]=useState(false),[busy,setBusy]=useState(false)
 const mounted=useRef(true),locked=useRef(false)
 const refresh=useCallback(()=>readMemories(workspace).then(values=>{if(mounted.current){setItems(orderedMemories(values));setError(false)}},()=>{if(mounted.current)setError(true)}).finally(()=>{if(mounted.current)setLoading(false)}),[workspace])
 useEffect(()=>{mounted.current=true;void refresh();return()=>{mounted.current=false}},[refresh])
 const save=async(values:readonly Memory[],remove:readonly string[]=[])=>{
  if(locked.current)return false
  locked.current=true;setBusy(true);setError(false)
  return writeMemories(workspace,values,remove).then(async()=>{await refresh();return true},()=>{if(mounted.current)setError(true);return false}).finally(()=>{locked.current=false;if(mounted.current)setBusy(false)})
 }
 const move=(id:string,direction:-1|1)=>{
  const index=items.findIndex(i=>i.id===id),other=items[index+direction],item=items[index]
  if(!item||!other)return Promise.resolve(false)
  return save([{...item,rank:other.rank},{...other,rank:item.rank}])
 }
 return {items,loading,error,busy,refresh,save,move}
}
