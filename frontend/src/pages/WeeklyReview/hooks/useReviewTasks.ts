import { useEffect, useState } from 'react'
import { ListCommitmentsAPI } from '@/apis/commitments/ListCommitmentsAPI'
import type { CommitmentRecord } from '@/objects/commitments/CommitmentRecord'
export function useReviewTasks() {
  const [tasks,setTasks]=useState<CommitmentRecord[]|null>(null)
  const [error,setError]=useState(false)
  const [revision,setRevision]=useState(0)
  useEffect(()=>{const update=()=>setRevision(n=>n+1);const events=['focus','threadkeeper-tasks'];events.forEach(e=>window.addEventListener(e,update));return()=>events.forEach(e=>window.removeEventListener(e,update))},[])
  useEffect(()=>{let active=true;void new ListCommitmentsAPI('').send().then(data=>{if(active){setTasks(data.commitments.map(v=>v.commitment));setError(false)}},()=>{if(active)setError(true)});return()=>{active=false}},[revision])
  return {tasks,error}
}
