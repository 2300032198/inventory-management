import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Loader2 } from 'lucide-react';

export type ButtonVariant = 'primary' | 'secondary' | 'forest' | 'ghost' | 'danger';

const VARIANT_CLASSES: Record<ButtonVariant, string> = {
  primary: 'bg-emerald text-white hover:bg-emerald-hover border-transparent shadow-sm',
  secondary: 'bg-white text-charcoal border-canvas-border hover:bg-canvas hover:border-charcoal/25',
  forest: 'bg-forest text-white hover:bg-forest-hover border-transparent shadow-sm',
  ghost: 'bg-transparent text-charcoal-secondary border-transparent hover:bg-canvas-subtle hover:text-charcoal',
  danger: 'bg-danger text-white hover:bg-danger/90 border-transparent shadow-sm',
};

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  loading?: boolean;
  children: ReactNode;
}

export function Button({
  variant = 'primary',
  loading = false,
  disabled,
  className = '',
  children,
  ...rest
}: ButtonProps) {
  return (
    <button
      {...rest}
      disabled={disabled || loading}
      className={`inline-flex items-center justify-center gap-2 rounded-lg border px-4 py-2.5 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-65 ${VARIANT_CLASSES[variant]} ${className}`}
    >
      {loading && <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />}
      {children}
    </button>
  );
}
