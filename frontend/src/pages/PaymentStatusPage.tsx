import {
  ArrowRight,
  Check,
  CheckCircle2,
  Clock,
  Copy,
  ExternalLink,
  FlaskConical,
  RefreshCw,
  XCircle,
} from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ProblemAlert } from '../components/ui/ProblemAlert'
import { StatusBadge } from '../components/ui/StatusBadge'
import { ApiError, paymentApi, simulatorApi } from '../lib/api'
import { formatCentsBRL, formatDateTimeBR } from '../lib/format'
import type { CheckoutResponse, PaymentResponse, SimulatorEventType } from '../types/api'

interface PaymentStatusPageProps {
  pollIntervalMs?: number
}

interface LocationState {
  initialCheckout?: CheckoutResponse
}

export function PaymentStatusPage({ pollIntervalMs = 2500 }: PaymentStatusPageProps) {
  const { id } = useParams<{ id: string }>()
  const location = useLocation()
  const initialCheckout = (location.state as LocationState | null)?.initialCheckout

  const [payment, setPayment] = useState<PaymentResponse | null>(() => {
    if (!initialCheckout || initialCheckout.paymentId !== id) return null
    return {
      id: initialCheckout.paymentId,
      invoiceId: initialCheckout.invoiceId,
      provider: initialCheckout.provider,
      externalTxId: initialCheckout.externalTxId,
      method: initialCheckout.method,
      amountCents: initialCheckout.totalCents,
      status: initialCheckout.status,
      qrCode: initialCheckout.qrCode,
      checkoutUrl: initialCheckout.checkoutUrl,
      expiresAt: initialCheckout.expiresAt,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    }
  })

  const [loading, setLoading] = useState(!payment)
  const [error, setError] = useState<unknown>(null)
  const [copied, setCopied] = useState(false)
  const [simBusy, setSimBusy] = useState<SimulatorEventType | null>(null)
  const [simNotice, setSimNotice] = useState<string | null>(null)
  const [simUnavailable, setSimUnavailable] = useState(false)

  const fetchPayment = useCallback(async () => {
    if (!id) return
    try {
      const latest = await paymentApi.getById(id)
      setPayment(latest)
      setError(null)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    void fetchPayment()
  }, [fetchPayment])

  const isPending = payment?.status === 'PENDING'

  useEffect(() => {
    if (!isPending || !id) return
    const timer = window.setInterval(() => {
      void fetchPayment()
    }, pollIntervalMs)
    return () => window.clearInterval(timer)
  }, [isPending, id, pollIntervalMs, fetchPayment])

  const handleCopyPix = async () => {
    if (!payment?.qrCode) return
    try {
      await navigator.clipboard.writeText(payment.qrCode)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      setCopied(false)
    }
  }

  const handleSimulate = async (eventType: SimulatorEventType) => {
    if (!payment) return
    setSimBusy(eventType)
    setSimNotice(null)
    setError(null)
    try {
      await simulatorApi.trigger(payment.externalTxId, eventType)
      setSimNotice('Evento de demonstração enviado. Atualizando status do pagamento...')
      await fetchPayment()
    } catch (err) {
      if (err instanceof ApiError && (err.status === 404 || err.status === 401 || err.status === 403)) {
        setSimUnavailable(true)
      } else {
        setError(err)
      }
    } finally {
      setSimBusy(null)
    }
  }

  if (loading && !payment) {
    return (
      <div className="mx-auto max-w-3xl space-y-4">
        <div className="h-12 animate-pulse rounded-xl bg-[var(--surface-1)]" />
        <div className="h-80 animate-pulse rounded-2xl bg-[var(--surface-1)]" />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--border-subtle)] pb-5">
        <div>
          <span className="font-mono-tabular text-[11px] uppercase tracking-[0.14em] text-[var(--copper)]">
            Acompanhamento em tempo real
          </span>
          <h1 className="mt-1 text-2xl font-bold text-[var(--ink-primary)] sm:text-3xl">
            Recibo de Pagamento
          </h1>
        </div>

        {payment && <StatusBadge status={payment.status} />}
      </div>

      {Boolean(error) && <ProblemAlert error={error} />}

      {payment && (
        <>
          <section className="surface-card grid grid-cols-1 gap-6 p-6 md:grid-cols-[220px_minmax(0,1fr)]">
            {/* Left QR Code */}
            <div className="flex flex-col items-center justify-center gap-3 rounded-2xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] p-4">
              {payment.qrCode ? (
                <div
                  data-testid="pix-qrcode"
                  className="rounded-xl bg-[#F2F0EB] p-3 shadow-sm"
                >
                  <QRCodeSVG
                    value={payment.qrCode}
                    size={168}
                    bgColor="#F2F0EB"
                    fgColor="#0E100F"
                    level="M"
                  />
                </div>
              ) : (
                <div className="grid h-44 w-44 place-items-center rounded-xl border border-dashed border-[var(--border-strong)] text-xs text-[var(--ink-tertiary)]">
                  Sem QR Code
                </div>
              )}

              <span className="font-mono-tabular text-[11px] text-[var(--ink-tertiary)]">
                {payment.method === 'PIX' ? 'Pix' : 'Cartão'}
              </span>
            </div>

            {/* Right Payment Details */}
            <div className="flex flex-col justify-between gap-5">
              <div className="space-y-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <div>
                    <p className="text-xs text-[var(--ink-secondary)]">Valor total da cobrança</p>
                    <p className="font-mono-tabular text-3xl font-bold text-[var(--ink-primary)]">
                      {formatCentsBRL(payment.amountCents)}
                    </p>
                  </div>

                  {isPending && (
                    <span className="inline-flex items-center gap-1.5 font-mono-tabular text-[11px] text-[var(--pending-amber)]">
                      <RefreshCw className="h-3 w-3 animate-spin" aria-hidden="true" />
                      Verificando pagamento
                    </span>
                  )}
                </div>

                {initialCheckout && initialCheckout.discountCents > 0 && (
                  <div className="flex flex-wrap gap-4 rounded-lg border border-[rgba(74,222,128,0.22)] bg-[var(--paid-soft)] px-3 py-2 font-mono-tabular text-xs text-[var(--paid-sage)]">
                    <span>Subtotal: {formatCentsBRL(initialCheckout.subtotalCents)}</span>
                    <span>Desconto: -{formatCentsBRL(initialCheckout.discountCents)}</span>
                  </div>
                )}

                <dl className="grid grid-cols-1 gap-2.5 text-xs sm:grid-cols-2">
                  <div className="surface-inset p-3">
                    <dt className="text-[var(--ink-tertiary)]">Código do pagamento</dt>
                    <dd className="mt-0.5 truncate font-mono-tabular text-[var(--ink-primary)]">
                      {payment.externalTxId}
                    </dd>
                  </div>
                  <div className="surface-inset p-3">
                    <dt className="text-[var(--ink-tertiary)]">Expira em</dt>
                    <dd className="mt-0.5 font-mono-tabular text-[var(--ink-primary)]">
                      {formatDateTimeBR(payment.expiresAt)}
                    </dd>
                  </div>
                </dl>

                {payment.qrCode && isPending && (
                  <div className="space-y-1.5">
                    <span className="text-xs text-[var(--ink-secondary)]">Pix copia e cola</span>
                    <div className="flex items-center gap-2">
                      <code className="flex-1 truncate rounded-lg border border-[var(--border-subtle)] bg-[var(--tray-inset)] px-3 py-2 font-mono-tabular text-[11px] text-[var(--ink-secondary)]">
                        {payment.qrCode}
                      </code>
                      <button
                        type="button"
                        onClick={handleCopyPix}
                        className="inline-flex shrink-0 items-center gap-1.5 rounded-lg border border-[var(--border-copper)] bg-[var(--copper-soft)] px-3 py-2 text-xs font-medium text-[var(--copper)] hover:bg-[var(--copper)] hover:text-[#0E100F]"
                      >
                        {copied ? (
                          <>
                            <Check className="h-3.5 w-3.5" aria-hidden="true" />
                            Copiado
                          </>
                        ) : (
                          <>
                            <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                            Copiar
                          </>
                        )}
                      </button>
                    </div>
                  </div>
                )}
              </div>

              {/* Outcome Banner */}
              {payment.status === 'PAID' && (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[rgba(74,222,128,0.3)] bg-[var(--paid-soft)] px-4 py-3">
                  <div className="flex items-center gap-2.5 text-sm font-medium text-[var(--paid-sage)]">
                    <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
                    Pagamento confirmado e assinatura ativada!
                  </div>
                  <Link
                    to="/dashboard"
                    className="inline-flex items-center gap-1.5 rounded-lg bg-[var(--paid-sage)] px-3.5 py-2 text-xs font-semibold text-[#0E100F] hover:opacity-90"
                  >
                    Ver minhas assinaturas
                    <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                  </Link>
                </div>
              )}

              {(payment.status === 'FAILED' || payment.status === 'EXPIRED') && (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[rgba(248,113,113,0.3)] bg-[var(--error-soft)] px-4 py-3">
                  <div className="flex items-center gap-2.5 text-sm font-medium text-[var(--error-coral)]">
                    <XCircle className="h-5 w-5" aria-hidden="true" />
                    {payment.status === 'FAILED'
                      ? 'Cobranca recusada pelo gateway.'
                      : 'Tempo limite do pagamento expirado.'}
                  </div>
                  <Link
                    to="/dashboard"
                    className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-strong)] px-3 py-1.5 text-xs font-medium text-[var(--ink-primary)] hover:bg-[var(--surface-2)]"
                  >
                    Ir para o Dashboard
                  </Link>
                </div>
              )}

              {payment.checkoutUrl && isPending && (
                <div className="flex items-center justify-between text-xs text-[var(--ink-tertiary)]">
                  <span className="inline-flex items-center gap-1.5">
                    <Clock className="h-3.5 w-3.5" aria-hidden="true" />
                    Atualizado em {formatDateTimeBR(payment.updatedAt)}
                  </span>
                  <a
                    href={payment.checkoutUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 text-[var(--copper)] hover:underline"
                  >
                    Link do gateway
                    <ExternalLink className="h-3 w-3" aria-hidden="true" />
                  </a>
                </div>
              )}
            </div>
          </section>

          {/* Demo Payment Controls */}
          {isPending && !simUnavailable && (
            <section className="surface-card space-y-3 border-dashed border-[var(--border-copper)] p-5">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-[0.1em] text-[var(--copper)] font-mono-tabular">
                <FlaskConical className="h-4 w-4" aria-hidden="true" />
                Modo demonstração
              </div>
              <p className="text-xs text-[var(--ink-secondary)]">
                Teste a mudança de status deste pagamento sem usar dinheiro real:
              </p>

              <div className="flex flex-wrap gap-2.5">
                <button
                  type="button"
                  disabled={simBusy !== null}
                  onClick={() => void handleSimulate('PAYMENT_PAID')}
                  className="rounded-lg bg-[var(--paid-sage)] px-3.5 py-2 text-xs font-semibold text-[#0E100F] hover:opacity-90 active:scale-[0.98] disabled:opacity-50"
                >
                  {simBusy === 'PAYMENT_PAID' ? 'Processando...' : 'Aprovar pagamento'}
                </button>
                <button
                  type="button"
                  disabled={simBusy !== null}
                  onClick={() => void handleSimulate('PAYMENT_FAILED')}
                  className="rounded-lg border border-[rgba(248,113,113,0.4)] bg-[var(--error-soft)] px-3.5 py-2 text-xs font-medium text-[var(--error-coral)] hover:bg-[rgba(248,113,113,0.2)] disabled:opacity-50"
                >
                  {simBusy === 'PAYMENT_FAILED' ? 'Processando...' : 'Simular falha'}
                </button>
                <button
                  type="button"
                  disabled={simBusy !== null}
                  onClick={() => void handleSimulate('PAYMENT_EXPIRED')}
                  className="rounded-lg border border-[rgba(251,191,36,0.35)] bg-[var(--pending-soft)] px-3.5 py-2 text-xs font-medium text-[var(--pending-amber)] hover:bg-[rgba(251,191,36,0.2)] disabled:opacity-50"
                >
                  {simBusy === 'PAYMENT_EXPIRED' ? 'Processando...' : 'Simular expiração'}
                </button>
              </div>

              {simNotice && (
                <p className="font-mono-tabular text-[11px] text-[var(--ink-secondary)]">
                  {simNotice}
                </p>
              )}
            </section>
          )}
        </>
      )}
    </div>
  )
}
