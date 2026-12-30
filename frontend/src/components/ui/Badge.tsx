import type { ReactNode } from 'react';

export type BadgeTone = 'neutral' | 'forest' | 'emerald' | 'warning' | 'orange' | 'danger';

const TONE_CLASSES: Record<BadgeTone, string> = {
  neutral: 'bg-canvas-subtle text-charcoal-secondary border-canvas-border',
  forest: 'bg-forest-muted text-forest border-forest/15',
  emerald: 'bg-emerald-soft text-forest border-emerald-border',
  warning: 'bg-warn-soft text-warn-text border-warn-border',
  orange: 'bg-accentOrange-soft text-accentOrange-text border-accentOrange-border',
  danger: 'bg-danger-soft text-danger-text border-danger-border',
};

interface BadgeProps {
  children: ReactNode;
  tone?: BadgeTone;
  className?: string;
}

export function Badge({ children, tone = 'neutral', className = '' }: BadgeProps) {
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-tight ${TONE_CLASSES[tone]} ${className}`}
    >
      {children}
    </span>
  );
}
