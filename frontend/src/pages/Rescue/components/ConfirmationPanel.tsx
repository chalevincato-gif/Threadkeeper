import type { RescuePage } from '../hooks/useRescue'
import { copy } from '../objects/copy'
import { Button } from '@/components/ui/Button'
export function ConfirmationPanel({page,zh}:{page:RescuePage;zh:boolean}) {
 const c=copy[zh?'zh':'en'],request=page.pending!
 const format=(value:string)=>new Intl.DateTimeFormat(zh?'zh-CN':'en-GB',{dateStyle:'medium',timeStyle:'short',timeZone:request.scenario.zoneId}).format(new Date(value))
 return <section className="space-y-4 rounded-2xl border border-clay bg-surface p-5" aria-label={c.confirmTitle}><h2 className="text-xl font-semibold">{c.confirmTitle}</h2><p className="text-sm text-soft">{c.confirmInfo}</p><p className="text-sm">{request.scenario.zoneId} · {c[request.strategy]}</p>
  <ul className="space-y-3">{request.blocks.map((block,i)=><li key={i} className="rounded-xl bg-muted/40 p-3 text-sm"><strong className="break-words">{block.title}</strong><p>{format(block.interval.start)} → {format(block.interval.end)}</p></li>)}</ul>
  <div className="space-y-2 border-t border-line pt-3">{[...new Set(request.blocks.map(b=>b.commitmentId))].map(id=>{const task=page.data?.commitments.find(t=>t.id===id),first=request.blocks.filter(b=>b.commitmentId===id).map(b=>b.interval.start).sort()[0];return !task?<p key={id} className="break-words text-xs">{request.blocks.find(b=>b.commitmentId===id)?.title} · {format(first)}</p>:<p key={id} className="break-words text-xs">{task?.title??request.blocks.find(b=>b.commitmentId===id)?.title} · {c.before}: {task?.nextActionDate??c.noPlan} → {c.after}: {format(first)} · {c.deadline}: {task?.deadline??c.noDeadline}</p>})}</div>
  {page.stage==='uncertain'?<><p role="alert">{c.uncertain}</p><Button variant="primary" disabled={page.busy} onClick={page.apply}>{c.retryApply}</Button></>:<div className="flex flex-wrap gap-3"><Button variant="primary" disabled={page.busy} onClick={page.apply}>{c.confirm}</Button><Button disabled={page.busy} onClick={page.back}>{c.cancel}</Button></div>}
 </section>
}
