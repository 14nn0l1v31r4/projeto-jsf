import { Coffee, Cookie, LampDesk, Layers } from 'lucide-react'
import type { CatalogResponse } from '../../types/api'

interface CatalogSwitcherProps {
  catalogs: CatalogResponse[]
  activeCode: string
  onSelect: (catalog: CatalogResponse) => void
}

function getCatalogIcon(code: string) {
  switch (code) {
    case 'COFFEE_ROAST':
      return Coffee
    case 'DESK_STUDIO':
      return LampDesk
    case 'GOURMET_CACAO':
      return Cookie
    default:
      return Layers
  }
}

export function CatalogSwitcher({ catalogs, activeCode, onSelect }: CatalogSwitcherProps) {
  return (
    <section aria-label="Catálogos disponíveis" className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="font-mono-tabular text-[11px] uppercase tracking-[0.12em] text-[var(--ink-tertiary)]">
          01 · Escolha o catálogo
        </span>
        <span className="text-xs text-[var(--ink-tertiary)]">
          Você pode assinar mais de um catálogo ao mesmo tempo
        </span>
      </div>

      <div
        role="tablist"
        aria-label="Catálogos temáticos"
        className="grid grid-cols-1 gap-3 sm:grid-cols-3"
      >
        {catalogs.map((catalog) => {
          const isActive = catalog.code === activeCode
          const Icon = getCatalogIcon(catalog.code)

          return (
            <button
              key={catalog.id}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => onSelect(catalog)}
              className={`group relative flex flex-col items-start gap-2.5 rounded-[var(--radius-md)] border p-4 text-left transition-all duration-200 active:scale-[0.985] ${
                isActive
                  ? 'border-[var(--border-copper)] bg-[var(--copper-soft)] shadow-[inset_0_1px_0_rgba(212,138,85,0.28)]'
                  : 'border-[var(--border-subtle)] bg-[var(--surface-1)] hover:border-[var(--border-strong)] hover:bg-[var(--surface-2)]'
              }`}
            >
              <span
                className={`grid h-8 w-8 place-items-center rounded-lg border ${
                  isActive
                    ? 'border-[var(--border-copper)] bg-[var(--copper)] text-[#0E100F]'
                    : 'border-[var(--border-subtle)] bg-[var(--tray-inset)] text-[var(--ink-secondary)] group-hover:text-[var(--copper)]'
                }`}
              >
                <Icon className="h-4 w-4" aria-hidden="true" />
              </span>

              <div>
                <p className="font-[var(--font-display)] text-base font-semibold tracking-[-0.02em] text-[var(--ink-primary)]">
                  {catalog.name}
                </p>
                <p className="mt-0.5 line-clamp-2 text-xs text-[var(--ink-secondary)]">
                  {catalog.tagline}
                </p>
              </div>
            </button>
          )
        })}
      </div>
    </section>
  )
}
