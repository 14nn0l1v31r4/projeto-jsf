import { Check } from 'lucide-react'
import { calculateAnnualSavingsPercent, formatCentsBRL } from '../../lib/format'
import type { BillingCycle, PlanResponse } from '../../types/api'

interface PlanSelectorProps {
  plans: PlanResponse[]
  selectedPlanCode: string
  billingCycle: BillingCycle
  onSelectPlan: (plan: PlanResponse) => void
  onChangeCycle: (cycle: BillingCycle) => void
}

export function PlanSelector({
  plans,
  selectedPlanCode,
  billingCycle,
  onSelectPlan,
  onChangeCycle,
}: PlanSelectorProps) {
  const samplePlan = plans[0]
  const savingsPercent = samplePlan
    ? calculateAnnualSavingsPercent(samplePlan.monthlyPriceCents, samplePlan.annualPriceCents)
    : 15

  return (
    <section aria-label="Selecao de plano" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <span className="font-mono-tabular text-[11px] uppercase tracking-[0.12em] text-[var(--ink-tertiary)]">
          02 · Plano e frequência
        </span>

        <div
          role="group"
          aria-label="Ciclo de cobranca"
          className="inline-flex rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] p-1"
        >
          <button
            type="button"
            aria-pressed={billingCycle === 'MONTHLY'}
            onClick={() => onChangeCycle('MONTHLY')}
            className={`rounded-lg px-3 py-1 text-xs font-medium transition-colors duration-150 ${
              billingCycle === 'MONTHLY'
                ? 'bg-[var(--surface-2)] text-[var(--ink-primary)] border border-[var(--border-strong)]'
                : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)] border border-transparent'
            }`}
          >
            Mensal
          </button>
          <button
            type="button"
            aria-pressed={billingCycle === 'ANNUAL'}
            onClick={() => onChangeCycle('ANNUAL')}
            className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-medium transition-colors duration-150 ${
              billingCycle === 'ANNUAL'
                ? 'bg-[var(--copper)] text-[#0E100F] font-semibold'
                : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
            }`}
          >
            Anual
            {savingsPercent > 0 && (
              <span
                className={`rounded px-1 py-0.5 font-mono-tabular text-[10px] ${
                  billingCycle === 'ANNUAL'
                    ? 'bg-[#0E100F]/15 text-[#0E100F]'
                    : 'bg-[var(--copper-soft)] text-[var(--copper)]'
                }`}
              >
                -{savingsPercent}%
              </span>
            )}
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        {plans.map((plan) => {
          const isSelected = plan.code === selectedPlanCode
          const priceCents = billingCycle === 'ANNUAL' ? plan.annualPriceCents : plan.monthlyPriceCents
          const monthlyEquivalent = Math.round(plan.annualPriceCents / 12)
          const isFeatured = plan.code === 'SIGNATURE'

          return (
            <button
              key={plan.id}
              type="button"
              aria-pressed={isSelected}
              onClick={() => onSelectPlan(plan)}
              className={`relative flex flex-col justify-between gap-4 rounded-[var(--radius-md)] border p-4 text-left transition-all duration-200 active:scale-[0.985] ${
                isSelected
                  ? 'border-[var(--border-copper)] bg-[var(--surface-2)] ring-1 ring-[var(--border-copper)]'
                  : 'border-[var(--border-subtle)] bg-[var(--surface-1)] hover:border-[var(--border-strong)]'
              }`}
            >
              <div className="space-y-1.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-[var(--font-display)] text-base font-semibold text-[var(--ink-primary)]">
                    {plan.name}
                  </span>
                  {isSelected ? (
                    <span className="grid h-5 w-5 place-items-center rounded-full bg-[var(--copper)] text-[#0E100F]">
                      <Check className="h-3 w-3 stroke-[3]" aria-hidden="true" />
                    </span>
                  ) : isFeatured ? (
                    <span className="rounded-full border border-[var(--border-copper)] bg-[var(--copper-soft)] px-2 py-0.5 font-mono-tabular text-[10px] text-[var(--copper)]">
                      Clube
                    </span>
                  ) : null}
                </div>

                <p className="text-xs text-[var(--ink-secondary)]">{plan.description}</p>
              </div>

              <div className="space-y-1 border-t border-[var(--border-subtle)] pt-3">
                <div className="flex items-baseline gap-1">
                  <span className="font-mono-tabular text-xl font-semibold text-[var(--ink-primary)]">
                    {formatCentsBRL(priceCents)}
                  </span>
                  <span className="text-xs text-[var(--ink-tertiary)]">
                    /{billingCycle === 'ANNUAL' ? 'ano' : 'mês'}
                  </span>
                </div>
                <div className="flex items-center justify-between text-[11px] font-mono-tabular">
                  <span className="text-[var(--copper)]">Até {plan.maxItems} itens por caixa</span>
                  {billingCycle === 'ANNUAL' && (
                    <span className="text-[var(--ink-tertiary)]">
                      ~{formatCentsBRL(monthlyEquivalent)}/mês
                    </span>
                  )}
                </div>
              </div>
            </button>
          )
        })}
      </div>
    </section>
  )
}
