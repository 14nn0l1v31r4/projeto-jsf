import type { PaymentStatus, SubscriptionStatus } from '../../types/api'

type AnyStatus = PaymentStatus | SubscriptionStatus

interface StatusConfig {
  label: string
  className: string
  dotClass: string
}

const STATUS_MAP: Record<AnyStatus, StatusConfig> = {
  ACTIVE: {
    label: 'Ativa',
    className: 'bg-[var(--paid-soft)] text-[var(--paid-sage)] border-[rgba(74,222,128,0.28)]',
    dotClass: 'bg-[var(--paid-sage)]',
  },
  PAID: {
    label: 'Pago',
    className: 'bg-[var(--paid-soft)] text-[var(--paid-sage)] border-[rgba(74,222,128,0.28)]',
    dotClass: 'bg-[var(--paid-sage)]',
  },
  PENDING: {
    label: 'Aguardando pagamento',
    className: 'bg-[var(--pending-soft)] text-[var(--pending-amber)] border-[rgba(251,191,36,0.28)]',
    dotClass: 'bg-[var(--pending-amber)] animate-pulse',
  },
  PENDING_PAYMENT: {
    label: 'Pagamento pendente',
    className: 'bg-[var(--pending-soft)] text-[var(--pending-amber)] border-[rgba(251,191,36,0.28)]',
    dotClass: 'bg-[var(--pending-amber)] animate-pulse',
  },
  PAST_DUE: {
    label: 'Em atraso',
    className: 'bg-[var(--pending-soft)] text-[var(--pending-amber)] border-[rgba(251,191,36,0.28)]',
    dotClass: 'bg-[var(--pending-amber)]',
  },
  FAILED: {
    label: 'Falhou',
    className: 'bg-[var(--error-soft)] text-[var(--error-coral)] border-[rgba(248,113,113,0.28)]',
    dotClass: 'bg-[var(--error-coral)]',
  },
  EXPIRED: {
    label: 'Expirado',
    className: 'bg-[var(--error-soft)] text-[var(--error-coral)] border-[rgba(248,113,113,0.28)]',
    dotClass: 'bg-[var(--error-coral)]',
  },
  CANCELED: {
    label: 'Cancelada',
    className: 'bg-[var(--error-soft)] text-[var(--error-coral)] border-[rgba(248,113,113,0.28)]',
    dotClass: 'bg-[var(--error-coral)]',
  },
}

interface StatusBadgeProps {
  status: AnyStatus
  className?: string
}

export function StatusBadge({ status, className = '' }: StatusBadgeProps) {
  const cfg = STATUS_MAP[status]
  return (
    <span
      data-status={status}
      className={`inline-flex items-center gap-2 rounded-full border px-2.5 py-1 text-[11px] font-medium uppercase tracking-[0.06em] font-mono-tabular ${cfg.className} ${className}`}
    >
      <span className={`h-1.5 w-1.5 rounded-full ${cfg.dotClass}`} aria-hidden="true" />
      {cfg.label}
    </span>
  )
}
