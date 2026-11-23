import { useCallback,useEffect,useRef,useState } from 'react'
import { ListPersonalRewardsAPI } from '@/apis/rewards/ListPersonalRewardsAPI'
import type { RewardMilestoneId } from '@/objects/rewards/RewardMilestoneId'
type Summary={earned:number;total:number}
/** Read-only, including every page. Reconciliation remains on the Rewards page. */
function countRewards(cursor:RewardMilestoneId|null=null,summary:Summary={earned:0,total:0}):Promise<Summary>{
 return new ListPersonalRewardsAPI(cursor,50).send().then(page=>{
  const next={earned:summary.earned+page.rewards.filter(r=>r.progress==='unlocked'||r.progress==='claimed').length,total:summary.total+page.rewards.length}
  return page.nextCursor?countRewards(page.nextCursor,next):next
 })
}
export function useHomeRewards(){
 const [summary,setSummary]=useState<Summary|null>(null),[error,setError]=useState(false)
 const generation=useRef(0)
 const refresh=useCallback(()=>{const ticket=++generation.current;return countRewards().then(result=>{if(ticket===generation.current){setSummary(result);setError(false)}},()=>{if(ticket===generation.current){setSummary(null);setError(true)}})},[])
 useEffect(()=>{void refresh();const update=()=>void refresh();const events=['focus','threadkeeper-tasks','threadkeeper-rewards'];events.forEach(e=>window.addEventListener(e,update));return()=>{generation.current+=1;events.forEach(e=>window.removeEventListener(e,update))}},[refresh])
 return {summary,error,refresh}
}
