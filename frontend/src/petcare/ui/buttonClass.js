/** 搬自导出稿 ui/Button.tsx：按钮共用一套描边 + 下沿加厚 + 按下去矮一截。 */
const TONE = {
  primary: 'border-outline bg-action text-on-action hover:bg-action-hover',
  secondary: 'border-outline bg-surface text-ink hover:bg-sunken',
  danger: 'border-danger bg-surface text-danger hover:bg-sunken',
  quiet: 'border-transparent text-ink hover:bg-sunken',
}

const SIZE = {
  sm: 'h-control-sm px-3 text-note',
  md: 'h-control px-4 text-body',
  lg: 'h-control-lg px-6 text-item',
}

export function buttonClass(variant = 'primary', size = 'md') {
  return `wobble-sm inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap border-2 border-b-4 font-bold transition-[background-color,transform] duration-150 ease-out active:translate-y-0.5 disabled:pointer-events-none disabled:opacity-45 ${TONE[variant]} ${SIZE[size]}`
}
