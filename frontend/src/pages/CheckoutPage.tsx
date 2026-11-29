import { ArrowLeft, CreditCard, Lock, QrCode, ShieldCheck, Tag } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ProblemAlert } from '../components/ui/ProblemAlert'
import { useBoxBuilder } from '../context/BoxBuilderContext'
import { subscriptionApi } from '../lib/api'
import { formatCentsBRL, generateIdempotencyKey } from '../lib/format'
import type { PaymentMethod } from '../types/api'

const SUGGESTED_COUPONS = [
  { code: 'BEMVINDO10', label: 'BEMVINDO10 · 10% off' },
  { code: 'CLUBE20', label: 'CLUBE20 · 20% off' },
]

export function CheckoutPage() {
  const navigate = useNavigate()
  const { catalogCode, catalog, planCode, plan, billingCycle, selectedItems, clearSelection } =
    useBoxBuilder()

  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('PIX')
  const [couponCode, setCouponCode] = useState('')
  const [idempotencyKey, setIdempotencyKey] = useState<string>(() => generateIdempotencyKey())
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const itemIds = useMemo(() => selectedItems.map((i) => i.id), [selectedItems])
  const fingerprint = `${catalogCode}:${planCode}:${billingCycle}:${itemIds.join(',')}:${couponCode.trim().toUpperCase()}:${paymentMethod}`

  // Generate a fresh Idempotency-Key whenever the order parameters change,
  // while keeping it identical across retries of the exact same submission.
  useEffect(() => {
    setIdempotencyKey(generateIdempotencyKey())
  }, [fingerprint])

  if (!plan || selectedItems.length === 0) {
    return (
      <div className="mx-auto max-w-xl py-12">
        <div className="surface-card space-y-4 p-8 text-center">
          <span className="font-mono-tabular text-[11px] uppercase tracking-[0.14em] text-[var(--copper)]">
            Bandeja vazia
          </span>
          <h1 className="text-2xl font-bold text-[var(--ink-primary)]">
            Monte sua caixa antes de finalizar
          </h1>
          <p className="text-sm text-[var(--ink-secondary)]">
            Escolha um catalogo, um plano e pelo menos 1 item para liberar o checkout.
          </p>
          <Link
            to="/"
            className="inline-flex items-center gap-2 rounded-xl bg-[var(--copper)] px-5 py-2.5 text-sm font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Voltar para os catalogos
          </Link>
        </div>
      </div>
    )
  }

  const subtotalCents =
    billingCycle === 'ANNUAL' ? plan.annualPriceCents : plan.monthlyPriceCents

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const normalizedCoupon = couponCode.trim().toUpperCase()
      const checkout = await subscriptionApi.checkout(
        {
          catalogCode,
          planCode: plan.code,
          billingCycle,
          itemIds,
          couponCode: normalizedCoupon || undefined,
          paymentMethod,
        },
        idempotencyKey,
      )
      clearSelection()
      navigate(`/payments/${checkout.paymentId}`, {
        state: { initialCheckout: checkout },
      })
    } catch (err) {
      setError(err)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--border-subtle)] pb-5">
        <div>
          <Link
            to={`/?catalog=${encodeURIComponent(catalogCode)}`}
            className="inline-flex items-center gap-1.5 text-xs text-[var(--ink-secondary)] hover:text-[var(--copper)]"
          >
            <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
            Alterar itens ou plano
          </Link>
          <h1 className="mt-1 text-2xl font-bold text-[var(--ink-primary)] sm:text-3xl">
            Finalizar Assinatura
          </h1>
        </div>
      </div>

      <form
        onSubmit={handleSubmit}
        className="grid grid-cols-1 items-start gap-8 lg:grid-cols-[minmax(0,1fr)_380px]"
      >
        <div className="space-y-6">
          {Boolean(error) && <ProblemAlert error={error} />}

          {/* Payment method */}
          <section className="surface-card space-y-4 p-5">
            <span className="font-mono-tabular text-[11px] uppercase tracking-[0.12em] text-[var(--ink-tertiary)]">
              01 · Forma de pagamento
            </span>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <button
                type="button"
                aria-pressed={paymentMethod === 'PIX'}
                onClick={() => setPaymentMethod('PIX')}
                className={`flex items-start gap-3 rounded-xl border p-4 text-left transition-all ${
                  paymentMethod === 'PIX'
                    ? 'border-[var(--border-copper)] bg-[var(--copper-soft)]'
                    : 'border-[var(--border-subtle)] bg-[var(--tray-inset)] hover:border-[var(--border-strong)]'
                }`}
              >
                <QrCode className="mt-0.5 h-5 w-5 text-[var(--copper)]" aria-hidden="true" />
                <div>
                  <p className="text-sm font-semibold text-[var(--ink-primary)]">Pix Instantâneo</p>
                  <p className="text-xs text-[var(--ink-secondary)]">
                    Aprovação rápida via QR Code ou copia e cola.
                  </p>
                </div>
              </button>

              <button
                type="button"
                aria-pressed={paymentMethod === 'CARD'}
                onClick={() => setPaymentMethod('CARD')}
                className={`flex items-start gap-3 rounded-xl border p-4 text-left transition-all ${
                  paymentMethod === 'CARD'
                    ? 'border-[var(--border-copper)] bg-[var(--copper-soft)]'
                    : 'border-[var(--border-subtle)] bg-[var(--tray-inset)] hover:border-[var(--border-strong)]'
                }`}
              >
                <CreditCard className="mt-0.5 h-5 w-5 text-[var(--copper)]" aria-hidden="true" />
                <div>
                  <p className="text-sm font-semibold text-[var(--ink-primary)]">Cartão</p>
                  <p className="text-xs text-[var(--ink-secondary)]">
                    Pagamento prático com renovação automática.
                  </p>
                </div>
              </button>
            </div>
          </section>

          {/* Coupon */}
          <section className="surface-card space-y-4 p-5">
            <div className="flex items-center justify-between">
              <label
                htmlFor="checkout-coupon"
                className="font-mono-tabular text-[11px] uppercase tracking-[0.12em] text-[var(--ink-tertiary)]"
              >
                02 · Cupom de desconto (opcional)
              </label>
              <Tag className="h-3.5 w-3.5 text-[var(--copper)]" aria-hidden="true" />
            </div>

            <input
              id="checkout-coupon"
              type="text"
              value={couponCode}
              onChange={(e) => setCouponCode(e.target.value.toUpperCase())}
              placeholder="Ex.: BEMVINDO10"
              className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] px-3.5 py-2.5 font-mono-tabular text-sm uppercase text-[var(--ink-primary)] placeholder:text-[var(--ink-muted)] focus:border-[var(--border-copper)]"
            />

            <div className="flex flex-wrap items-center gap-2 text-xs">
              <span className="text-[var(--ink-tertiary)]">Cupons disponiveis:</span>
              {SUGGESTED_COUPONS.map((c) => (
                <button
                  key={c.code}
                  type="button"
                  onClick={() => setCouponCode(c.code)}
                  className="rounded-full border border-[var(--border-subtle)] bg-[var(--tray-inset)] px-2.5 py-1 font-mono-tabular text-[11px] text-[var(--copper)] hover:border-[var(--border-copper)]"
                >
                  {c.label}
                </button>
              ))}
            </div>
          </section>
        </div>

        {/* Order Summary */}
        <aside className="surface-card space-y-4 p-5">
          <div className="border-b border-[var(--border-subtle)] pb-4">
            <span className="font-mono-tabular text-[10px] uppercase tracking-[0.14em] text-[var(--copper)]">
              Resumo transparente
            </span>
            <h2 className="mt-0.5 text-lg font-semibold text-[var(--ink-primary)]">
              {catalog?.name ?? catalogCode}
            </h2>
            <p className="text-xs text-[var(--ink-secondary)]">
              Plano {plan.name} · Ciclo {billingCycle === 'ANNUAL' ? 'Anual (-15%)' : 'Mensal'}
            </p>
          </div>

          <ul className="surface-inset space-y-2 p-3">
            {selectedItems.map((item, idx) => (
              <li
                key={item.id}
                className="flex items-center justify-between gap-2 text-xs text-[var(--ink-primary)]"
              >
                <span className="truncate">
                  <span className="mr-2 font-mono-tabular text-[10px] text-[var(--copper)]">
                    {String(idx + 1).padStart(2, '0')}
                  </span>
                  {item.name}
                </span>
                <span className="shrink-0 font-mono-tabular text-[10px] text-[var(--ink-tertiary)]">
                  {item.sku}
                </span>
              </li>
            ))}
          </ul>

          <div className="space-y-2 border-t border-[var(--border-subtle)] pt-3 text-xs">
            <div className="flex justify-between text-[var(--ink-secondary)]">
              <span>Subtotal do plano</span>
              <span className="font-mono-tabular text-[var(--ink-primary)]">
                {formatCentsBRL(subtotalCents)}
              </span>
            </div>
            <div className="flex justify-between text-[var(--ink-secondary)]">
              <span>Frete curado</span>
              <span className="font-mono-tabular text-[var(--paid-sage)]">Incluso</span>
            </div>
            {couponCode.trim() && (
              <div className="flex justify-between text-[var(--ink-secondary)]">
                <span>Cupom informado</span>
                <span className="font-mono-tabular text-[var(--copper)]">
                  {couponCode.trim().toUpperCase()}
                </span>
              </div>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--copper)] px-4 py-3 text-sm font-semibold text-[#0E100F] transition-all duration-150 hover:bg-[var(--copper-hover)] active:scale-[0.98] disabled:opacity-50"
          >
            <Lock className="h-4 w-4" aria-hidden="true" />
            {submitting ? 'Gerando cobrança...' : 'Confirmar e gerar pagamento'}
          </button>

          <p className="flex items-center justify-center gap-1.5 text-[11px] text-[var(--ink-tertiary)]">
            <ShieldCheck className="h-3.5 w-3.5 text-[var(--copper)]" aria-hidden="true" />
            Pagamento seguro · Cancele quando quiser
          </p>
        </aside>
      </form>
    </div>
  )
}
