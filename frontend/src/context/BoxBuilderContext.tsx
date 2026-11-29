import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import type { BillingCycle, BoxItemResponse, CatalogResponse, PlanResponse } from '../types/api'

const STORAGE_KEY = 'boxclube.builder.v1'

interface StoredBuilderState {
  catalogCode: string
  catalog: CatalogResponse | null
  planCode: string
  plan: PlanResponse | null
  billingCycle: BillingCycle
  selectedItems: BoxItemResponse[]
}

const DEFAULT_STATE: StoredBuilderState = {
  catalogCode: 'COFFEE_ROAST',
  catalog: null,
  planCode: 'SIGNATURE',
  plan: null,
  billingCycle: 'MONTHLY',
  selectedItems: [],
}

interface BoxBuilderContextValue extends StoredBuilderState {
  setCatalogCode: (code: string, catalog?: CatalogResponse | null) => void
  syncCatalogMeta: (catalog: CatalogResponse) => void
  selectPlan: (plan: PlanResponse) => void
  setBillingCycle: (cycle: BillingCycle) => void
  toggleItem: (item: BoxItemResponse, maxItems: number) => void
  removeItem: (itemId: string) => void
  clearSelection: () => void
}

const BoxBuilderContext = createContext<BoxBuilderContextValue | null>(null)

function readInitialState(): StoredBuilderState {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return DEFAULT_STATE
    const parsed = JSON.parse(raw) as Partial<StoredBuilderState>
    return {
      catalogCode: parsed.catalogCode || DEFAULT_STATE.catalogCode,
      catalog: parsed.catalog ?? null,
      planCode: parsed.planCode || DEFAULT_STATE.planCode,
      plan: parsed.plan ?? null,
      billingCycle: parsed.billingCycle === 'ANNUAL' ? 'ANNUAL' : 'MONTHLY',
      selectedItems: Array.isArray(parsed.selectedItems) ? parsed.selectedItems : [],
    }
  } catch {
    return DEFAULT_STATE
  }
}

export function BoxBuilderProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<StoredBuilderState>(() => readInitialState())

  useEffect(() => {
    try {
      sessionStorage.setItem(STORAGE_KEY, JSON.stringify(state))
    } catch {
      // ignore storage failure
    }
  }, [state])

  const setCatalogCode = useCallback((code: string, catalog?: CatalogResponse | null) => {
    setState((prev) => {
      if (prev.catalogCode === code) {
        return catalog ? { ...prev, catalog } : prev
      }
      return {
        ...prev,
        catalogCode: code,
        catalog: catalog ?? null,
        selectedItems: [],
      }
    })
  }, [])

  const syncCatalogMeta = useCallback((catalog: CatalogResponse) => {
    setState((prev) => (prev.catalogCode === catalog.code ? { ...prev, catalog } : prev))
  }, [])

  const selectPlan = useCallback((plan: PlanResponse) => {
    setState((prev) => ({
      ...prev,
      planCode: plan.code,
      plan,
      selectedItems: prev.selectedItems.slice(0, plan.maxItems),
    }))
  }, [])

  const setBillingCycle = useCallback((billingCycle: BillingCycle) => {
    setState((prev) => ({ ...prev, billingCycle }))
  }, [])

  const toggleItem = useCallback((item: BoxItemResponse, maxItems: number) => {
    setState((prev) => {
      const exists = prev.selectedItems.some((existing) => existing.id === item.id)
      if (exists) {
        return {
          ...prev,
          selectedItems: prev.selectedItems.filter((existing) => existing.id !== item.id),
        }
      }
      if (prev.selectedItems.length >= maxItems) {
        return prev
      }
      return {
        ...prev,
        selectedItems: [...prev.selectedItems, item],
      }
    })
  }, [])

  const removeItem = useCallback((itemId: string) => {
    setState((prev) => ({
      ...prev,
      selectedItems: prev.selectedItems.filter((item) => item.id !== itemId),
    }))
  }, [])

  const clearSelection = useCallback(() => {
    setState((prev) => ({
      ...prev,
      selectedItems: [],
    }))
  }, [])

  const value = useMemo<BoxBuilderContextValue>(
    () => ({
      ...state,
      setCatalogCode,
      syncCatalogMeta,
      selectPlan,
      setBillingCycle,
      toggleItem,
      removeItem,
      clearSelection,
    }),
    [state, setCatalogCode, syncCatalogMeta, selectPlan, setBillingCycle, toggleItem, removeItem, clearSelection],
  )

  return <BoxBuilderContext.Provider value={value}>{children}</BoxBuilderContext.Provider>
}

export function useBoxBuilder(): BoxBuilderContextValue {
  const ctx = useContext(BoxBuilderContext)
  if (!ctx) {
    throw new Error('useBoxBuilder must be used inside BoxBuilderProvider')
  }
  return ctx
}
