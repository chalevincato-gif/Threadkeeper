/** Little Paper: a folded note with a quiet expression. */
export function LittlePaper({mood='calm',className='h-12 w-12'}:{mood?:'calm'|'happy'|'curious'|'sleepy';className?:string}) {
  return <svg viewBox="0 0 64 64" fill="none" aria-hidden="true" className={className}>
    <path d="m19 10 23 2 10 12-3 27a5 5 0 0 1-6 4l-27-3a5 5 0 0 1-4-6l3-31a5 5 0 0 1 4-5Z" fill="var(--tk-paper)" stroke="var(--tk-paper-line)" strokeWidth="1.6" strokeLinejoin="round"/>
    <path d="m42 12-1 11 11 1" fill="var(--tk-clay-soft)" stroke="var(--tk-paper-line)" strokeWidth="1.4" strokeLinejoin="round"/>
    <path d="m17 53-3 4m30-2 3 3" stroke="var(--tk-paper-line)" strokeWidth="1.6" strokeLinecap="round"/>
    {mood==='happy'?<path d="M24 32q2-3 4 0m8 1q2-3 4 0m-13 7q5 5 10 0" stroke="var(--tk-paper-ink)" strokeWidth="1.8" strokeLinecap="round"/>:
      mood==='sleepy'?<path d="m24 33 4 1m8 0 4 1m-10 7 4 .3" stroke="var(--tk-paper-ink)" strokeWidth="1.8" strokeLinecap="round"/>:
      <><circle cx="26" cy="33" r="1.6" fill="var(--tk-paper-ink)"/><circle cx="38" cy={mood==='curious'?32:34} r={mood==='curious'?2:1.6} fill="var(--tk-paper-ink)"/><path d={mood==='curious'?'m30 41 4 .4':'M29 41q3 2 6 .5'} stroke="var(--tk-paper-ink)" strokeWidth="1.6" strokeLinecap="round"/></>}
    <path d="m20 45 6 .7" stroke="var(--tk-paper-line)" strokeWidth="1.2" strokeLinecap="round" opacity=".5"/>
  </svg>
}
