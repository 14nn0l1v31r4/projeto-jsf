import { ArrowRight, PackageOpen, Trash2, X } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { formatCentsBRL } from '../../lib/format'
import type { BillingCycle, BoxItemResponse, CatalogResponse, PlanResponse } from '../../types/api'

interface LiveBoxTrayProps {
  catalog: CatalogResponse | null
  plan: PlanResponse | null
  billingCycle: BillingCycle
  selectedItems: BoxItemResponse[]
  onRemoveItem: (itemId: string) => void
  onClearAll: () => void
  onProceed: () => void
}

export function LiveBoxTray({
  catalog,
  plan,
  billingCycle,
  selectedItems,
  onRemoveItem,
  onClearAll,
  onProceed,
}: LiveBoxTrayProps) {
  const maxItems = plan?.maxItems ?? 4
  const filledCount = selectedItems.length
  const fillPercent = Math.min(100, Math.round((filledCount / Math.max(1, maxItems)) * 100))
  const totalCents = plan
    ? billingCycle === 'ANNUAL'
      ? plan.annualPriceCents
      : plan.monthlyPriceCents
    : 0
  const slots = Array.from({ length: maxItems }, (_, index) => selectedItems[index] ?? null)

  return (
    <aside
      aria-label="Bandeja da sua caixa"
      className="surface-card flex flex-col gap-4 p-5 lg:sticky lg:top-24"
    >
      <div className="flex items-start justify-between gap-3 border-b border-[var(--border-subtle)] pb-4">
        <div>
          <span className="font-mono-tabular text-[10px] uppercase tracking-[0.14em] text-[var(--copper)]">
            Sua caixa
          </span>
          <h2 className="mt-0.5 text-lg font-semibold text-[var(--ink-primary)]">
            {catalog?.name ?? 'Seleção atual'}
          </h2>
          <p className="text-xs text-[var(--ink-secondary)]">
            Plano {plan?.name ?? '—'} · {billingCycle === 'ANNUAL' ? 'Anual' : 'Mensal'}
          </p>
        </div>

        <div className="flex flex-col items-end gap-1">
          <span
            data-testid="tray-counter"
            aria-live="polite"
            className={`rounded-lg border px-2.5 py-1 font-mono-tabular text-xs font-semibold ${
              filledCount === maxItems
                ? 'border-[rgba(74,222,128,0.35)] bg-[var(--paid-soft)] text-[var(--paid-sage)]'
                : 'border-[var(--border-copper)] bg-[var(--copper-soft)] text-[var(--copper)]'
            }`}
          >
            {filledCount}/{maxItems} itens
          </span>
          {filledCount > 0 && (
            <button
              type="button"
              onClick={onClearAll}
              className="inline-flex items-center gap-1 text-[11px] text-[var(--ink-tertiary)] hover:text-[var(--error-coral)]"
            >
              <Trash2 className="h-3 w-3" aria-hidden="true" />
              Limpar
            </button>
          )}
        </div>
      </div>

      {/* Progress bar */}
      <div className="space-y-1.5">
        <div className="h-1.5 w-full overflow-hidden rounded-full bg-[var(--tray-inset)]">
          <div
            className="h-full rounded-full bg-[var(--copper)] transition-all duration-200"
            style={{ width: `${fillPercent}%` }}
          />
        </div>
        <p className="text-[11px] text-[var(--ink-tertiary)]">
          {filledCount === 0
            ? 'Escolha de 1 até o limite do plano para montar sua entrega.'
            : filledCount < maxItems
              ? `Você ainda pode adicionar ${maxItems - filledCount} ${
                  maxItems - filledCount === 1 ? 'item' : 'itens'
                } nesta caixa.`
              : 'Caixa completa! Pronta para seguir ao checkout.'}
        </p>
      </div>

      {/* Recessed physical slots */}
      <div className="surface-inset space-y-2 p-3">
        <AnimatePresence initial={false}>
          {slots.map((item, idx) => {
            const slotNumber = String(idx + 1).padStart(2, '0')
            if (!item) {
              return (
                <div
                  key={`empty-${slotNumber}`}
                  className="flex items-center justify-between rounded-lg border border-dashed border-white/[0.08] px-3 py-2.5 text-xs text-[var(--ink-muted)]"
                >
                  <span className="font-mono-tabular">ITEM {slotNumber}</span>
                  <span>Espaço livre</span>
                </div>
              )
            }

            return (
              <motion.div
                key={item.id}
                layout
                initial={{ opacity: 0, y: 6, scale: 0.98 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, scale: 0.96 }}
                transition={{ duration: 0.18, ease: [0.23, 1, 0.32, 1] }}
                className="flex items-center justify-between gap-2 rounded-lg border border-[var(--border-copper)] bg-[var(--surface-2)] px-3 py-2"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-mono-tabular text-[10px] text-[var(--copper)]">
                      {slotNumber}
                    </span>
                    <span className="truncate text-xs font-medium text-[var(--ink-primary)]">
                      {item.name}
                    </span>
                  </div>
                  <p className="pl-5 font-mono-tabular text-[10px] text-[var(--ink-tertiary)]">
                    {item.sku} · {item.category}
                  </p>
                </div>
                <button
                  type="button"
                  aria-label={`Remover ${item.name}`}
                  onClick={() => onRemoveItem(item.id)}
                  className="grid h-6 w-6 shrink-0 place-items-center rounded-md text-[var(--ink-tertiary)] hover:bg-white/[0.06] hover:text-[var(--error-coral)]"
                >
                  <X className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </motion.div>
            )
          })}
        </AnimatePresence>
      </div>

      {/* Pricing & CTA */}
      <div className="space-y-3 border-t border-[var(--border-subtle)] pt-4">
        <div className="flex items-baseline justify-between">
          <div>
            <p className="text-xs text-[var(--ink-secondary)]">Total do ciclo</p>
            <p className="text-[11px] text-[var(--ink-tertiary)]">Frete incluso · Cupom no checkout</p>
          </div>
          <span
            data-testid="tray-total"
            className="font-mono-tabular text-2xl font-semibold text-[var(--ink-primary)]"
          >
            {formatCentsBRL(totalCents)}
          </span>
        </div>

        <button
          type="button"
          disabled={filledCount === 0 || !plan}
          onClick={onProceed}
          className="flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--copper)] px-4 py-3 text-sm font-semibold text-[#0E100F] transition-all duration-150 hover:bg-[var(--copper-hover)] active:scale-[0.98] disabled:cursor-not-allowed disabled:opacity-40"
        >
          {filledCount === 0 ? (
            <>
              <PackageOpen className="h-4 w-4" aria-hidden="true" />
              Escolha ao menos 1 item
            </>
          ) : (
            <>
              Ir para o Checkout
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </>
          )}
        </button>
      </div>
    </aside>
  )
}
