const paths: Record<string, string> = {
  play: 'M8 5v14l11-7L8 5Z',
  home: 'M3 10.5 12 3l9 7.5M5 9.5V21h14V9.5',
  sun: 'M12 4v2m0 12v2M4 12h2m12 0h2M6.3 6.3l1.4 1.4m8.6 8.6 1.4 1.4M6.3 17.7l1.4-1.4m8.6-8.6 1.4-1.4M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z',
  inbox: 'M4 13h4l2 3h4l2-3h4M4 13 6 5h12l2 8v6H4v-6Z',
  list: 'M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01',
  clock: 'M12 7v5l3 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z',
  calendar: 'M4 6h16v14H4V6Zm4-3v4m8-4v4M4 10h16',
  scale: 'M12 4v16M6 8h12M6 8 3 15h6L6 8Zm12 0-3 7h6l-3-7ZM8 20h8',
  chart: 'M4 20V4m0 16h16M9 16v-5m5 5V7m5 9v-7',
  settings: 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Zm8-3a8 8 0 0 0-.2-1.6l2-1.5-2-3.5-2.3 1a8 8 0 0 0-2.7-1.6L14.5 2h-5l-.3 2.4a8 8 0 0 0-2.7 1.6l-2.3-1-2 3.5 2 1.5A8 8 0 0 0 4 12c0 .5.1 1 .2 1.6l-2 1.5 2 3.5 2.3-1a8 8 0 0 0 2.7 1.6L9.5 22h5l.3-2.4a8 8 0 0 0 2.7-1.6l2.3 1 2-3.5-2-1.5A8 8 0 0 0 20 12Z',
  plus: 'M12 5v14M5 12h14',
  check: 'm5 13 4 4L19 7',
  alert: 'M12 4 3 20h18L12 4Zm0 5v5m0 3v.01',
  moon: 'M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5Z',
  arrow: 'M5 12h14m-5-5 5 5-5 5',
  spark: 'M12 3v4m0 10v4M3 12h4m10 0h4M6.3 6.3l2.8 2.8m5.8 5.8 2.8 2.8m0-11.4-2.8 2.8m-5.8 5.8-2.8 2.8',
  book: 'M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5V5.5Zm0 15A2.5 2.5 0 0 1 6.5 18H20',
}

export type IconName = keyof typeof paths

export function Icon({ name, className = 'h-4 w-4' }: { name: IconName; className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.6"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
    >
      <path d={paths[name]} />
    </svg>
  )
}
