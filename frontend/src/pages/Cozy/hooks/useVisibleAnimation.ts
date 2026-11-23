import {useEffect,useRef} from 'react'
/** Visibility is a DOM boundary, never part of study/reward calculations. */
export function useVisibleAnimation<T extends HTMLElement>(){
 const element=useRef<T>(null)
 useEffect(()=>{
  const node=element.current
  if(!node)return
  const visibility={intersects:true}
  const sync=()=>node.style.setProperty('--cozy-play',visibility.intersects&&!document.hidden?'running':'paused')
  const observer=new IntersectionObserver(entries=>{visibility.intersects=entries.some(e=>e.isIntersecting);sync()})
  observer.observe(node);document.addEventListener('visibilitychange',sync);sync()
  return()=>{observer.disconnect();document.removeEventListener('visibilitychange',sync)}
 },[])
 return element
}
