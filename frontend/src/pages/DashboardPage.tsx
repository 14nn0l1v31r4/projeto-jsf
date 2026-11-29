import {
  ArrowUpRight,
  Calendar,
  Check,
  Package,
  Plus,
  ReceiptText,
  RefreshCw,
  SlidersHorizontal,
  X,
} from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { ProblemAlert } from '../components/ui/ProblemAlert'
import { StatusBadge } from '../components/ui/StatusBadge'
import { catalogApi, paymentApi, subscriptionApi } from '../lib/api'
import { formatCentsBRL, formatDateBR, formatDateTimeBR } from '../lib/format'
import type {
  BillingCycle,
  BoxItemResponse,
  CatalogResponse,
  PaymentResponse,
  PlanResponse,
  SubscriptionDetailsResponse,
} from '../types/api'

interface EditingState {
  subscription: SubscriptionDetailsResponse
  catalogItems: BoxItemResponse[]
  loadingItems: boolean
  newPlanCode: string
  newBillingCycle: BillingCycle
  selectedItemIds: string[]
  saving: boolean
}

export function DashboardPage() {
  const [subscriptions, setSubscriptions] = useState<SubscriptionDetailsResponse[]>([])
  const [payments, setPayments] = useState<PaymentResponse[]>([])
  const [catalogs, setCatalogs] = useState<CatalogResponse[]>([])
  const [plans, setPlans] = useState<PlanResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)

  const [editing, setEditing] = useState<EditingState | null>(null)
  const [confirmCancelId, setConfirmCancelId] = useState<string | null>(null)
  const [cancelingId, setCancelingId] = useState<string | null>(null)

  const loadDashboard = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [subs, pays, cats, fetchedPlans] = await Promise.all([
        subscriptionApi.listMine(),
        paymentApi.listMine(),
        catalogApi.listCatalogs(),
        catalogApi.listPlans(),
      ])
      setSubscriptions(subs)
      setPayments(pays)
      setCatalogs(cats)
      setPlans(fetchedPlans)
    } catch (err) {
      setError(err)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadDashboard()
  }, [loadDashboard])

  const activeOrPendingCatalogCodes = useMemo(
    () =>
      new Set(
        subscriptions
          .filter((s) => s.status === 'ACTIVE' || s.status === 'PENDING_PAYMENT')
          .map((s) => s.catalog.code),
      ),
    [subscriptions],
  )

  const nextAvailableCatalog = useMemo(
    () => catalogs.find((c) => !activeOrPendingCatalogCodes.has(c.code)) ?? null,
    [catalogs, activeOrPendingCatalogCodes],
  )

  const activeCount = subscriptions.filter((s) => s.status === 'ACTIVE').length
  const pendingCount = subscriptions.filter((s) => s.status === 'PENDING_PAYMENT').length

  const openChangePlan = async (sub: SubscriptionDetailsResponse) => {
    setError(null)
    setConfirmCancelId(null)
    setEditing({
      subscription: sub,
      catalogItems: [],
      loadingItems: true,
      newPlanCode: sub.plan.code,
      newBillingCycle: sub.billingCycle,
      selectedItemIds: sub.items.map((i) => i.id),
      saving: false,
    })

    try {
      const items = await catalogApi.listItems(sub.catalog.code)
      setEditing((prev) =>
        prev && prev.subscription.id === sub.id
          ? { ...prev, catalogItems: items, loadingItems: false }
          : prev,
      )
    } catch (err) {
      setError(err)
      setEditing(null)
    }
  }

  const handlePlanSelectChange = (newPlanCode: string) => {
    setEditing((prev) => {
      if (!prev) return null
      const matched = plans.find((p) => p.code === newPlanCode)
      const cap = matched?.maxItems ?? prev.subscription.plan.maxItems
      return {
        ...prev,
        newPlanCode,
        selectedItemIds: prev.selectedItemIds.slice(0, cap),
      }
    })
  }

  const toggleEditItem = (itemId: string, maxItems: number) => {
    setEditing((prev) => {
      if (!prev) return null
      const exists = prev.selectedItemIds.includes(itemId)
      if (exists) {
        return { ...prev, selectedItemIds: prev.selectedItemIds.filter((id) => id !== itemId) }
      }
      if (prev.selectedItemIds.length >= maxItems) return prev
      return { ...prev, selectedItemIds: [...prev.selectedItemIds, itemId] }
    })
  }

  const handleSavePlanChange = async () => {
    if (!editing || editing.selectedItemIds.length === 0) return
    setEditing((prev) => (prev ? { ...prev, saving: true } : null))
    setError(null)
    try {
      const updated = await subscriptionApi.changePlan(editing.subscription.id, {
        newPlanCode: editing.newPlanCode,
        newBillingCycle: editing.newBillingCycle,
        newItemIds: editing.selectedItemIds,
      })
      setSubscriptions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)))
      setEditing(null)
    } catch (err) {
      setError(err)
      setEditing((prev) => (prev ? { ...prev, saving: false } : null))
    }
  }

  const handleCancelSubscription = async (subId: string) => {
    setCancelingId(subId)
    setError(null)
    try {
      const result = await subscriptionApi.cancel(subId)
      setSubscriptions((prev) =>
        prev.map((s) =>
          s.id === subId ? { ...s, status: result.status, canceledAt: result.canceledAt } : s,
        ),
      )
      setConfirmCancelId(null)
      if (editing?.subscription.id === subId) {
        setEditing(null)
      }
    } catch (err) {
      setError(err)
    } finally {
      setCancelingId(null)
    }
  }

  const editingPlanMeta = editing
    ? plans.find((p) => p.code === editing.newPlanCode) ?? editing.subscription.plan
    : null

  return (
    <div className="space-y-8">
      {/* Header */}
      <section className="flex flex-wrap items-end justify-between gap-4 border-b border-[var(--border-subtle)] pb-6">
        <div className="space-y-1.5">
          <span className="font-mono-tabular text-[11px] uppercase tracking-[0.14em] text-[var(--copper)]">
            Área do assinante
          </span>
          <h1 className="text-3xl font-bold text-[var(--ink-primary)]">Minhas Assinaturas</h1>
          <div className="flex flex-wrap gap-3 pt-1 font-mono-tabular text-xs text-[var(--ink-secondary)]">
            <span>{activeCount} ativa(s)</span>
            <span>·</span>
            <span>{pendingCount} pendente(s)</span>
            <span>·</span>
            <span>{payments.length} pagamento(s)</span>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={() => void loadDashboard()}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3.5 py-2 text-xs font-medium text-[var(--ink-secondary)] hover:border-[var(--border-strong)] hover:text-[var(--ink-primary)]"
          >
            <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
            Atualizar
          </button>

          <Link
            to={
              nextAvailableCatalog
                ? `/?catalog=${encodeURIComponent(nextAvailableCatalog.code)}`
                : '/'
            }
            className="inline-flex items-center gap-1.5 rounded-xl bg-[var(--copper)] px-4 py-2 text-xs font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)] active:scale-[0.98]"
          >
            <Plus className="h-3.5 w-3.5" aria-hidden="true" />
            {nextAvailableCatalog ? 'Assinar outro catálogo' : 'Explorar catálogos'}
          </Link>
        </div>
      </section>

      {Boolean(error) && <ProblemAlert error={error} />}

      {/* Subscriptions Grid */}
      <section aria-label="Assinaturas por catalogo" className="space-y-4">
        {loading ? (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {[1, 2].map((n) => (
              <div
                key={n}
                className="h-56 animate-pulse rounded-2xl border border-[var(--border-subtle)] bg-[var(--surface-1)]"
              />
            ))}
          </div>
        ) : subscriptions.length === 0 ? (
          <div className="surface-card space-y-3 p-10 text-center">
            <Package className="mx-auto h-8 w-8 text-[var(--copper)]" aria-hidden="true" />
            <h2 className="text-xl font-semibold text-[var(--ink-primary)]">
              Voce ainda nao tem assinaturas
            </h2>
            <p className="mx-auto max-w-md text-sm text-[var(--ink-secondary)]">
              Escolha um dos nossos catalogos curados (Torra & Grao, Mesa & Foco ou Cacau & Origem) e
              monte sua primeira caixa agora.
            </p>
            <Link
              to="/"
              className="mt-2 inline-flex items-center gap-2 rounded-xl bg-[var(--copper)] px-5 py-2.5 text-sm font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)]"
            >
              Montar minha primeira caixa
            </Link>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            {subscriptions.map((sub) => {
              const isEditingThis = editing?.subscription.id === sub.id
              const isConfirmingCancel = confirmCancelId === sub.id
              const cyclePrice =
                sub.billingCycle === 'ANNUAL'
                  ? sub.plan.annualPriceCents
                  : sub.plan.monthlyPriceCents

              return (
                <article key={sub.id} className="surface-card flex flex-col justify-between gap-4 p-5">
                  <div className="space-y-4">
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <h2 className="text-xl font-bold text-[var(--ink-primary)]">
                          {sub.catalog.name}
                        </h2>
                        <p className="text-xs text-[var(--ink-secondary)]">
                          Plano {sub.plan.name} · {sub.billingCycle === 'ANNUAL' ? 'Anual' : 'Mensal'} ·{' '}
                          <span className="font-mono-tabular text-[var(--ink-primary)]">
                            {formatCentsBRL(cyclePrice)}
                          </span>
                        </p>
                      </div>
                      <StatusBadge status={sub.status} />
                    </div>

                    <div className="grid grid-cols-2 gap-2 text-xs">
                      <div className="surface-inset p-2.5">
                        <span className="flex items-center gap-1 text-[10px] uppercase text-[var(--ink-tertiary)]">
                          <Calendar className="h-3 w-3" aria-hidden="true" />
                          Criada em
                        </span>
                        <p className="mt-0.5 font-mono-tabular text-[var(--ink-primary)]">
                          {formatDateBR(sub.createdAt)}
                        </p>
                      </div>
                      <div className="surface-inset p-2.5">
                        <span className="text-[10px] uppercase text-[var(--ink-tertiary)]">
                          {sub.canceledAt ? 'Cancelada em' : 'Fim do ciclo'}
                        </span>
                        <p className="mt-0.5 font-mono-tabular text-[var(--ink-primary)]">
                          {sub.canceledAt
                            ? formatDateBR(sub.canceledAt)
                            : formatDateBR(sub.currentPeriodEnd)}
                        </p>
                      </div>
                    </div>

                    <div className="space-y-2">
                      <span className="font-mono-tabular text-[10px] uppercase tracking-[0.1em] text-[var(--ink-tertiary)]">
                        Itens selecionados ({sub.items.length}/{sub.plan.maxItems})
                      </span>
                      <div className="flex flex-wrap gap-1.5">
                        {sub.items.map((item) => (
                          <span
                            key={item.id}
                            className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] bg-[var(--tray-inset)] px-2.5 py-1 text-xs text-[var(--ink-primary)]"
                          >
                            <span className="font-mono-tabular text-[10px] text-[var(--copper)]">
                              {item.sku}
                            </span>
                            {item.name}
                          </span>
                        ))}
                      </div>
                    </div>

                    {/* Inline Change Plan Drawer */}
                    {isEditingThis && editing && editingPlanMeta && (
                      <div className="surface-inset space-y-4 border-[var(--border-copper)] p-4">
                        <div className="flex items-center justify-between">
                          <span className="font-mono-tabular text-[11px] uppercase text-[var(--copper)]">
                            Alterar plano e itens ({sub.catalog.name})
                          </span>
                          <button
                            type="button"
                            aria-label="Fechar edicao"
                            onClick={() => setEditing(null)}
                            className="text-[var(--ink-tertiary)] hover:text-[var(--ink-primary)]"
                          >
                            <X className="h-4 w-4" />
                          </button>
                        </div>

                        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                          <div className="space-y-1">
                            <label
                              htmlFor={`plan-${sub.id}`}
                              className="text-[11px] text-[var(--ink-secondary)]"
                            >
                              Novo plano
                            </label>
                            <select
                              id={`plan-${sub.id}`}
                              value={editing.newPlanCode}
                              onChange={(e) => handlePlanSelectChange(e.target.value)}
                              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3 py-2 text-xs text-[var(--ink-primary)]"
                            >
                              {plans.map((p) => (
                                <option key={p.code} value={p.code}>
                                  {p.name} (ate {p.maxItems} itens)
                                </option>
                              ))}
                            </select>
                          </div>

                          <div className="space-y-1">
                            <label
                              htmlFor={`cycle-${sub.id}`}
                              className="text-[11px] text-[var(--ink-secondary)]"
                            >
                              Novo ciclo
                            </label>
                            <select
                              id={`cycle-${sub.id}`}
                              value={editing.newBillingCycle}
                              onChange={(e) =>
                                setEditing((prev) =>
                                  prev
                                    ? { ...prev, newBillingCycle: e.target.value as BillingCycle }
                                    : null,
                                )
                              }
                              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3 py-2 text-xs text-[var(--ink-primary)]"
                            >
                              <option value="MONTHLY">Mensal</option>
                              <option value="ANNUAL">Anual (-15%)</option>
                            </select>
                          </div>
                        </div>

                        <div className="space-y-2">
                          <div className="flex items-center justify-between text-[11px]">
                            <span className="text-[var(--ink-secondary)]">
                              Selecione itens do catalogo
                            </span>
                            <span className="font-mono-tabular text-[var(--copper)]">
                              {editing.selectedItemIds.length}/{editingPlanMeta.maxItems}
                            </span>
                          </div>

                          {editing.loadingItems ? (
                            <p className="text-xs text-[var(--ink-tertiary)]">Carregando itens...</p>
                          ) : (
                            <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-2">
                              {editing.catalogItems.map((item) => {
                                const selected = editing.selectedItemIds.includes(item.id)
                                const disabled =
                                  !selected &&
                                  editing.selectedItemIds.length >= editingPlanMeta.maxItems
                                return (
                                  <button
                                    key={item.id}
                                    type="button"
                                    disabled={disabled}
                                    onClick={() => toggleEditItem(item.id, editingPlanMeta.maxItems)}
                                    className={`flex items-center justify-between rounded-lg border px-2.5 py-2 text-left text-xs ${
                                      selected
                                        ? 'border-[var(--border-copper)] bg-[var(--copper-soft)] text-[var(--ink-primary)]'
                                        : 'border-[var(--border-subtle)] bg-[var(--surface-1)] text-[var(--ink-secondary)] disabled:opacity-40'
                                    }`}
                                  >
                                    <span className="truncate">{item.name}</span>
                                    {selected && (
                                      <Check className="h-3.5 w-3.5 shrink-0 text-[var(--copper)]" />
                                    )}
                                  </button>
                                )
                              })}
                            </div>
                          )}
                        </div>

                        <div className="flex justify-end gap-2">
                          <button
                            type="button"
                            onClick={() => setEditing(null)}
                            className="rounded-lg border border-[var(--border-subtle)] px-3 py-1.5 text-xs text-[var(--ink-secondary)]"
                          >
                            Voltar
                          </button>
                          <button
                            type="button"
                            disabled={editing.saving || editing.selectedItemIds.length === 0}
                            onClick={() => void handleSavePlanChange()}
                            className="rounded-lg bg-[var(--copper)] px-3.5 py-1.5 text-xs font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)] disabled:opacity-45"
                          >
                            {editing.saving ? 'Salvando...' : 'Salvar alteracao'}
                          </button>
                        </div>
                      </div>
                    )}
                  </div>

                  {/* Card Actions */}
                  {(sub.status === 'ACTIVE' || sub.status === 'PENDING_PAYMENT') && (
                    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[var(--border-subtle)] pt-3.5">
                      {sub.status === 'ACTIVE' ? (
                        <button
                          type="button"
                          onClick={() => void openChangePlan(sub)}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-strong)] bg-[var(--surface-2)] px-3 py-1.5 text-xs font-medium text-[var(--ink-primary)] hover:border-[var(--border-copper)]"
                        >
                          <SlidersHorizontal className="h-3.5 w-3.5 text-[var(--copper)]" />
                          Trocar plano
                        </button>
                      ) : (
                        <span className="text-[11px] text-[var(--pending-amber)]">
                          Aguardando confirmacao do pagamento
                        </span>
                      )}

                      {isConfirmingCancel ? (
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => setConfirmCancelId(null)}
                            className="text-xs text-[var(--ink-tertiary)] hover:text-[var(--ink-primary)]"
                          >
                            Manter
                          </button>
                          <button
                            type="button"
                            disabled={cancelingId === sub.id}
                            onClick={() => void handleCancelSubscription(sub.id)}
                            className="rounded-lg bg-[var(--error-coral)] px-3 py-1.5 text-xs font-semibold text-[#0E100F] disabled:opacity-50"
                          >
                            {cancelingId === sub.id ? 'Cancelando...' : 'Confirmar cancelamento'}
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmCancelId(sub.id)}
                          className="rounded-lg border border-[rgba(248,113,113,0.28)] px-3 py-1.5 text-xs font-medium text-[var(--error-coral)] hover:bg-[var(--error-soft)]"
                        >
                          Cancelar
                        </button>
                      )}
                    </div>
                  )}
                </article>
              )
            })}
          </div>
        )}
      </section>

      {/* Payment History Table */}
      <section aria-label="Historico de pagamentos" className="space-y-3">
        <div className="flex items-center gap-2">
          <ReceiptText className="h-4 w-4 text-[var(--copper)]" aria-hidden="true" />
          <h2 className="text-xl font-bold text-[var(--ink-primary)]">Historico de Pagamentos</h2>
        </div>

        <div className="surface-card overflow-x-auto">
          {payments.length === 0 ? (
            <p className="p-6 text-sm text-[var(--ink-secondary)]">
              Nenhum pagamento registrado ate o momento.
            </p>
          ) : (
            <table className="w-full min-w-[640px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-[var(--border-subtle)] font-mono-tabular text-[10px] uppercase tracking-[0.1em] text-[var(--ink-tertiary)]">
                  <th className="px-4 py-3">Data</th>
                  <th className="px-4 py-3">Transacao</th>
                  <th className="px-4 py-3">Metodo</th>
                  <th className="px-4 py-3">Valor</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Recibo</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--border-subtle)]">
                {payments.map((pay) => (
                  <tr key={pay.id} className="hover:bg-white/[0.02]">
                    <td className="px-4 py-3 font-mono-tabular text-[var(--ink-secondary)]">
                      {formatDateTimeBR(pay.createdAt)}
                    </td>
                    <td className="px-4 py-3 font-mono-tabular text-[var(--ink-primary)]">
                      {pay.externalTxId}
                    </td>
                    <td className="px-4 py-3 font-mono-tabular text-[var(--ink-secondary)]">
                      {pay.method}
                    </td>
                    <td className="px-4 py-3 font-mono-tabular font-medium text-[var(--ink-primary)]">
                      {formatCentsBRL(pay.amountCents)}
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge status={pay.status} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      <Link
                        to={`/payments/${pay.id}`}
                        className="inline-flex items-center gap-1 font-medium text-[var(--copper)] hover:underline"
                      >
                        Abrir
                        <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </section>
    </div>
  )
}
