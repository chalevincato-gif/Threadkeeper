import type { ButtonHTMLAttributes } from 'react'

type Variant = 'primary' | 'secondary' | 'danger' | 'success' | 'ghost'
type Size = 'sm' | 'md'

const variantClasses: Record<Variant, string> = {
  primary: 'bg-clay text-on-accent hover:bg-clay/90 shadow-sm',
  secondary: 'border border-line bg-surface text-ink hover:bg-muted',
  danger: 'border border-danger/35 bg-surface text-danger hover:bg-danger-soft',
  success: 'bg-sage text-on-accent hover:bg-sage/90 shadow-sm',
  ghost: 'text-soft hover:bg-muted hover:text-ink',
}

const sizeClasses: Record<Size, string> = {
  sm: 'px-2.5 py-1 text-xs',
  md: 'px-3.5 py-2 text-sm',
}

export function Button({
  variant = 'secondary',
  size = 'md',
  className = '',
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: Variant; size?: Size }) {
  return (
    <button
      {...rest}
      className={`inline-flex items-center justify-center gap-1.5 rounded-lg font-medium transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${variantClasses[variant]} ${sizeClasses[size]} ${className}`}
    />
  )
}
