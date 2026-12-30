import type { LucideIcon } from 'lucide-react';
import { Badge, type BadgeTone } from './Badge';

interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  description: string;
  badgeLabel?: string;
  badgeTone?: BadgeTone;
}

export function EmptyState({
  icon: Icon,
  title,
  description,
  badgeLabel,
  badgeTone = 'neutral',
}: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center rounded-lg border border-dashed border-canvas-border bg-canvas px-6 py-8 text-center">
      <div className="flex h-10 w-10 items-center justify-center rounded-full border border-canvas-border bg-white text-forest">
        <Icon className="h-5 w-5" aria-hidden="true" />
      </div>
      <p className="mt-3 text-sm font-semibold text-charcoal">{title}</p>
      <p className="mt-1 max-w-sm text-xs leading-relaxed text-charcoal-muted">{description}</p>
      {badgeLabel && (
        <Badge tone={badgeTone} className="mt-3">
          {badgeLabel}
        </Badge>
      )}
    </div>
  );
}
