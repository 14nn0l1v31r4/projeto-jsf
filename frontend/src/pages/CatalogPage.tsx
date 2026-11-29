import { Check, Plus, RefreshCw } from 'lucide-react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { CatalogSwitcher } from '../components/catalog/CatalogSwitcher'
import { LiveBoxTray } from '../components/catalog/LiveBoxTray'
import { PlanSelector } from '../components/catalog/PlanSelector'
import { ProblemAlert } from '../components/ui/ProblemAlert'
import { useBoxBuilder } from '../context/BoxBuilderContext'
import { catalogApi } from '../lib/api'
import type { BoxItemResponse, CatalogResponse, PlanResponse } from '../types/api'

export function CatalogPage() {
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const {
    catalogCode,
    catalog,
    planCode,
    plan,
    billingCycle,
    selectedItems,
    setCatalogCode,
    syncCatalogMeta,
    selectPlan,
    setBillingCycle,
    toggleItem,
    removeItem,
    clearSelection,
  } = useBoxBuilder()

  const [catalogs, setCatalogs] = useState<CatalogResponse[]>([])
  const [plans, setPlans] = useState<PlanResponse[]>([])
  const [items, setItems] = useState<BoxItemResponse[]>([])
  const [activeCategory, setActiveCategory] = useState<string>('ALL')
  const [loadingBase, setLoadingBase] = useState(true)
  const [loadingItems, setLoadingItems] = useState(true)
  const [error, setError] = useState<unknown>(null)

  const queryCatalog = searchParams.get('catalog')

  useEffect(() => {
    if (queryCatalog && queryCatalog !== catalogCode) {
      setCatalogCode(queryCatalog)
    }
  }, [queryCatalog, catalogCode, setCatalogCode])

  const loadBaseData = useCallback(async () => {
    setLoadingBase(true)
    setError(null)
    try {
      const [fetchedCatalogs, fetchedPlans] = await Promise.all([
        catalogApi.listCatalogs(),
        catalogApi.listPlans(),
      ])
      setCatalogs(fetchedCatalogs)
      setPlans(fetchedPlans)

      const matchedPlan = fetchedPlans.find((p) => p.code === planCode) ?? fetchedPlans[0]
      if (matchedPlan && (!plan || plan.code !== matchedPlan.code)) {
        selectPlan(matchedPlan)
      }

      const desiredCode = queryCatalog || catalogCode
      const matchedCatalog = fetchedCatalogs.find((c) => c.code === desiredCode) ?? fetchedCatalogs[0]
      if (matchedCatalog) {
        if (matchedCatalog.code !== catalogCode) {
          setCatalogCode(matchedCatalog.code, matchedCatalog)
        } else {
          syncCatalogMeta(matchedCatalog)
        }
      }
    } catch (err) {
      setError(err)
    } finally {
      setLoadingBase(false)
    }
  }, [catalogCode, plan, planCode, queryCatalog, selectPlan, setCatalogCode, syncCatalogMeta])

  const loadItems = useCallback(async (code: string) => {
    setLoadingItems(true)
    setError(null)
    try {
      const fetchedItems = await catalogApi.listItems(code)
      setItems(fetchedItems)
      setActiveCategory('ALL')
    } catch (err) {
      setError(err)
    } finally {
      setLoadingItems(false)
    }
  }, [])

  useEffect(() => {
    void loadBaseData()
  }, [loadBaseData])

  useEffect(() => {
    if (catalogCode) {
      void loadItems(catalogCode)
    }
  }, [catalogCode, loadItems])

  const categories = useMemo(() => {
    const unique = Array.from(new Set(items.map((i) => i.category)))
    return ['ALL', ...unique]
  }, [items])

  const visibleItems = useMemo(() => {
    if (activeCategory === 'ALL') return items
    return items.filter((item) => item.category === activeCategory)
  }, [items, activeCategory])

  const activeCatalog = catalog ?? catalogs.find((c) => c.code === catalogCode) ?? null
  const activePlan = plan ?? plans.find((p) => p.code === planCode) ?? plans[0] ?? null
  const maxItems = activePlan?.maxItems ?? 4
  const selectedIds = useMemo(() => new Set(selectedItems.map((i) => i.id)), [selectedItems])
  const isAtQuota = selectedItems.length >= maxItems

  const handleSelectCatalog = (nextCatalog: CatalogResponse) => {
    setCatalogCode(nextCatalog.code, nextCatalog)
    setSearchParams({ catalog: nextCatalog.code }, { replace: true })
  }

  return (
    <div className="space-y-8">
      {/* Compact editorial hero */}
      <section className="flex flex-col justify-between gap-4 border-b border-[var(--border-subtle)] pb-6 md:flex-row md:items-end">
        <div className="max-w-2xl space-y-2">
          <span className="inline-flex items-center gap-2 font-mono-tabular text-[11px] uppercase tracking-[0.14em] text-[var(--copper)]">
            Clube de Assinaturas
          </span>
          <h1 className="text-3xl font-bold tracking-[-0.03em] text-[var(--ink-primary)] sm:text-4xl">
            Monte sua caixa do seu jeito.
          </h1>
          <p className="text-sm text-[var(--ink-secondary)] sm:text-base">
            Escolha seu catálogo favorito, defina o plano e selecione os itens da sua próxima entrega.
            Você pode manter assinaturas em diferentes catálogos ao mesmo tempo.
          </p>
        </div>

        <div className="flex items-center gap-4 text-xs font-mono-tabular text-[var(--ink-tertiary)]">
          <div className="rounded-lg border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3 py-2">
            <span className="block text-[10px] uppercase">Cupom boas-vindas</span>
            <span className="text-[var(--copper)]">BEMVINDO10</span>
          </div>
          <div className="rounded-lg border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3 py-2">
            <span className="block text-[10px] uppercase">Plano anual</span>
            <span className="text-[var(--paid-sage)]">-15% OFF</span>
          </div>
        </div>
      </section>

      {Boolean(error) && (
        <div className="space-y-3">
          <ProblemAlert error={error} />
          <button
            type="button"
            onClick={() => {
              void loadBaseData()
              void loadItems(catalogCode)
            }}
            className="inline-flex items-center gap-2 rounded-lg border border-[var(--border-strong)] bg-[var(--surface-1)] px-3.5 py-2 text-xs font-medium text-[var(--ink-primary)] hover:bg-[var(--surface-2)]"
          >
            <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
            Tentar novamente
          </button>
        </div>
      )}

      {/* Asymmetric 2-column workbench */}
      <div className="grid grid-cols-1 items-start gap-8 lg:grid-cols-[minmax(0,1fr)_360px]">
        <div className="space-y-8">
          {loadingBase ? (
            <div className="space-y-4">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                {[1, 2, 3].map((n) => (
                  <div
                    key={n}
                    className="h-28 animate-pulse rounded-[var(--radius-md)] border border-[var(--border-subtle)] bg-[var(--surface-1)]"
                  />
                ))}
              </div>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                {[1, 2, 3].map((n) => (
                  <div
                    key={n}
                    className="h-36 animate-pulse rounded-[var(--radius-md)] border border-[var(--border-subtle)] bg-[var(--surface-1)]"
                  />
                ))}
              </div>
            </div>
          ) : (
            <>
              <CatalogSwitcher
                catalogs={catalogs}
                activeCode={catalogCode}
                onSelect={handleSelectCatalog}
              />

              <PlanSelector
                plans={plans}
                selectedPlanCode={activePlan?.code ?? planCode}
                billingCycle={billingCycle}
                onSelectPlan={selectPlan}
                onChangeCycle={setBillingCycle}
              />
            </>
          )}

          {/* Curated Items Grid */}
          <section aria-label="Itens do catalogo" className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <span className="font-mono-tabular text-[11px] uppercase tracking-[0.12em] text-[var(--ink-tertiary)]">
                  03 · Itens de {activeCatalog?.name ?? catalogCode}
                </span>
                {activeCatalog?.description && (
                  <p className="mt-0.5 text-xs text-[var(--ink-secondary)]">
                    {activeCatalog.description}
                  </p>
                )}
              </div>

              {categories.length > 2 && (
                <div className="flex flex-wrap gap-1.5">
                  {categories.map((cat) => {
                    const active = cat === activeCategory
                    return (
                      <button
                        key={cat}
                        type="button"
                        onClick={() => setActiveCategory(cat)}
                        className={`rounded-full border px-2.5 py-1 text-[11px] font-medium transition-colors ${
                          active
                            ? 'border-[var(--border-copper)] bg-[var(--copper-soft)] text-[var(--copper)]'
                            : 'border-[var(--border-subtle)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
                        }`}
                      >
                        {cat === 'ALL' ? 'Todos' : cat}
                      </button>
                    )
                  })}
                </div>
              )}
            </div>

            {loadingItems ? (
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {[1, 2, 3, 4].map((n) => (
                  <div
                    key={n}
                    className="h-32 animate-pulse rounded-[var(--radius-md)] border border-[var(--border-subtle)] bg-[var(--surface-1)]"
                  />
                ))}
              </div>
            ) : (
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {visibleItems.map((item) => {
                  const isSelected = selectedIds.has(item.id)
                  const disabled = !isSelected && isAtQuota

                  return (
                    <button
                      key={item.id}
                      type="button"
                      disabled={disabled}
                      aria-pressed={isSelected}
                      onClick={() => toggleItem(item, maxItems)}
                      className={`group flex flex-col justify-between gap-3 rounded-[var(--radius-md)] border p-4 text-left transition-all duration-150 active:scale-[0.985] ${
                        isSelected
                          ? 'border-[var(--border-copper)] bg-[var(--surface-2)] shadow-[inset_0_1px_0_rgba(212,138,85,0.25)]'
                          : disabled
                            ? 'cursor-not-allowed border-[var(--border-subtle)] bg-[var(--surface-1)]/60 opacity-45'
                            : 'border-[var(--border-subtle)] bg-[var(--surface-1)] hover:border-[var(--border-strong)] hover:bg-[var(--surface-2)]'
                      }`}
                    >
                      <div className="space-y-1.5">
                        <div className="flex items-center justify-between gap-2">
                          <span className="rounded bg-[var(--tray-inset)] px-2 py-0.5 font-mono-tabular text-[10px] text-[var(--ink-tertiary)]">
                            {item.sku}
                          </span>
                          <span className="rounded-full border border-[var(--border-subtle)] px-2 py-0.5 text-[10px] text-[var(--ink-secondary)]">
                            {item.category}
                          </span>
                        </div>
                        <h3 className="font-[var(--font-display)] text-base font-semibold text-[var(--ink-primary)]">
                          {item.name}
                        </h3>
                        <p className="text-xs text-[var(--ink-secondary)]">{item.description}</p>
                      </div>

                      <div className="flex items-center justify-between border-t border-[var(--border-subtle)] pt-2.5 text-xs font-medium">
                        <span
                          className={
                            isSelected ? 'text-[var(--copper)]' : 'text-[var(--ink-tertiary)]'
                          }
                        >
                          {isSelected
                            ? 'Na sua caixa'
                            : disabled
                              ? 'Limite do plano atingido'
                              : 'Adicionar à caixa'}
                        </span>
                        <span
                          className={`grid h-6 w-6 place-items-center rounded-md border ${
                            isSelected
                              ? 'border-[var(--border-copper)] bg-[var(--copper)] text-[#0E100F]'
                              : 'border-[var(--border-subtle)] bg-[var(--tray-inset)] text-[var(--ink-secondary)] group-hover:border-[var(--border-copper)] group-hover:text-[var(--copper)]'
                          }`}
                        >
                          {isSelected ? (
                            <Check className="h-3.5 w-3.5 stroke-[3]" aria-hidden="true" />
                          ) : (
                            <Plus className="h-3.5 w-3.5" aria-hidden="true" />
                          )}
                        </span>
                      </div>
                    </button>
                  )
                })}
              </div>
            )}
          </section>
        </div>

        <LiveBoxTray
          catalog={activeCatalog}
          plan={activePlan}
          billingCycle={billingCycle}
          selectedItems={selectedItems}
          onRemoveItem={removeItem}
          onClearAll={clearSelection}
          onProceed={() => navigate('/checkout')}
        />
      </div>
    </div>
  )
}
