import { useEffect, useId, useRef } from 'react'
import type { ReactNode } from 'react'
import { useI18n } from '@/system/i18n/useI18n'

export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null)
  const id = useId()
  const { language } = useI18n()
  useEffect(() => {
    const dialog = ref.current
    dialog?.showModal()
    return () => dialog?.close()
  }, [])
  return <dialog ref={ref} aria-labelledby={id} onCancel={onClose}
    onClick={e => { if (e.target === ref.current) onClose() }}
    className="m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-xl overflow-y-auto rounded-2xl border border-line bg-surface p-5 text-ink shadow-2xl backdrop:bg-black/40 sm:p-7">
    <div className="mb-5 flex items-center justify-between gap-4"><h2 id={id} className="text-xl font-semibold">{title}</h2>
      <button type="button" aria-label={language === 'zh' ? '关闭' : 'Close'} onClick={onClose} className="rounded-lg px-3 py-1.5 text-xl text-soft hover:bg-muted">×</button></div>
    {children}
  </dialog>
}
