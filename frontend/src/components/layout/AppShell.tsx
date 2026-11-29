import { Layers, LogOut, Menu, Package, ReceiptText, User, X } from 'lucide-react'
import { useState } from 'react'
import type { ReactNode } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { useBoxBuilder } from '../../context/BoxBuilderContext'

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  `inline-flex items-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors duration-150 ${
    isActive
      ? 'bg-[var(--copper-soft)] text-[var(--copper)] border border-[var(--border-copper)]'
      : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)] hover:bg-white/[0.04] border border-transparent'
  }`

export function AppShell({ children }: { children: ReactNode }) {
  const { user, isAuthenticated, logout } = useAuth()
  const { selectedItems } = useBoxBuilder()
  const navigate = useNavigate()
  const [mobileOpen, setMobileOpen] = useState(false)

  const handleLogout = () => {
    logout()
    setMobileOpen(false)
    navigate('/')
  }

  return (
    <div className="flex min-h-screen flex-col bg-[var(--espresso-canvas)] text-[var(--ink-primary)]">
      <header className="sticky top-0 z-30 border-b border-[var(--border-subtle)] bg-[#0E100F]/85 backdrop-blur-md">
        <div className="mx-auto flex max-w-[1240px] items-center justify-between gap-4 px-5 py-3.5 sm:px-6">
          <div className="flex items-center gap-6">
            <Link to="/" className="flex items-center gap-2.5 group" onClick={() => setMobileOpen(false)}>
              <span className="grid h-7 w-7 place-items-center rounded-[7px] bg-[var(--copper)] font-mono-tabular text-xs font-bold text-[#0E100F] transition-transform duration-150 group-hover:scale-105">
                BX
              </span>
              <span className="font-[var(--font-display)] text-lg font-bold tracking-[-0.03em] text-[var(--ink-primary)]">
                BoxClube
              </span>
            </Link>

            <nav aria-label="Principal" className="hidden items-center gap-1.5 md:flex">
              <NavLink to="/" end className={navLinkClass}>
                <Layers className="h-3.5 w-3.5" aria-hidden="true" />
                Catálogos
              </NavLink>
              <NavLink to="/checkout" className={navLinkClass}>
                <Package className="h-3.5 w-3.5" aria-hidden="true" />
                Checkout
                {selectedItems.length > 0 && (
                  <span className="rounded-full bg-[var(--copper)] px-1.5 py-0.2 font-mono-tabular text-[11px] font-semibold text-[#0E100F]">
                    {selectedItems.length}
                  </span>
                )}
              </NavLink>
              <NavLink to="/dashboard" className={navLinkClass}>
                <ReceiptText className="h-3.5 w-3.5" aria-hidden="true" />
                Minhas Assinaturas
              </NavLink>
            </nav>
          </div>

          <div className="hidden items-center gap-3 md:flex">
            {isAuthenticated && user ? (
              <>
                <div className="flex items-center gap-2 rounded-full border border-[var(--border-subtle)] bg-[var(--surface-1)] px-3 py-1 text-xs text-[var(--ink-secondary)]">
                  <User className="h-3.5 w-3.5 text-[var(--copper)]" aria-hidden="true" />
                  <span className="max-w-[140px] truncate text-[var(--ink-primary)]">{user.name}</span>
                </div>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] px-3 py-1.5 text-xs font-medium text-[var(--ink-secondary)] hover:border-[var(--border-strong)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
                >
                  <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
                  Sair
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="rounded-lg px-3 py-1.5 text-sm font-medium text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]"
                >
                  Entrar
                </Link>
                <Link
                  to="/register"
                  className="rounded-lg bg-[var(--copper)] px-3.5 py-1.5 text-sm font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)] active:scale-[0.97]"
                >
                  Criar conta
                </Link>
              </>
            )}
          </div>

          <button
            type="button"
            aria-label={mobileOpen ? 'Fechar menu' : 'Abrir menu'}
            onClick={() => setMobileOpen((prev) => !prev)}
            className="grid h-9 w-9 place-items-center rounded-lg border border-[var(--border-subtle)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)] md:hidden"
          >
            {mobileOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
          </button>
        </div>

        {mobileOpen && (
          <div className="border-t border-[var(--border-subtle)] bg-[var(--surface-1)] px-5 py-4 md:hidden">
            <div className="flex flex-col gap-2">
              <NavLink to="/" end className={navLinkClass} onClick={() => setMobileOpen(false)}>
                <Layers className="h-4 w-4" />
                Catálogos
              </NavLink>
              <NavLink to="/checkout" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                <Package className="h-4 w-4" />
                Checkout ({selectedItems.length})
              </NavLink>
              <NavLink to="/dashboard" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                <ReceiptText className="h-4 w-4" />
                Minhas Assinaturas
              </NavLink>
              <div className="mt-2 border-t border-[var(--border-subtle)] pt-3">
                {isAuthenticated && user ? (
                  <div className="flex items-center justify-between">
                    <span className="text-xs text-[var(--ink-secondary)]">{user.email}</span>
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] px-3 py-1.5 text-xs text-[var(--ink-primary)]"
                    >
                      <LogOut className="h-3.5 w-3.5" />
                      Sair
                    </button>
                  </div>
                ) : (
                  <div className="flex gap-2">
                    <Link
                      to="/login"
                      onClick={() => setMobileOpen(false)}
                      className="flex-1 rounded-lg border border-[var(--border-strong)] py-2 text-center text-sm font-medium text-[var(--ink-primary)]"
                    >
                      Entrar
                    </Link>
                    <Link
                      to="/register"
                      onClick={() => setMobileOpen(false)}
                      className="flex-1 rounded-lg bg-[var(--copper)] py-2 text-center text-sm font-semibold text-[#0E100F]"
                    >
                      Criar conta
                    </Link>
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </header>

      <main className="mx-auto w-full max-w-[1240px] flex-1 px-5 py-8 sm:px-6">{children}</main>

      <footer className="border-t border-[var(--border-subtle)] py-6 text-xs text-[var(--ink-tertiary)]">
        <div className="mx-auto flex max-w-[1240px] flex-col items-start justify-between gap-2 px-5 sm:flex-row sm:items-center sm:px-6">
          <span>© 2026 BoxClube · Clube de assinaturas</span>
          <span>Frete incluso em todos os planos · Cancele quando quiser</span>
        </div>
      </footer>
    </div>
  )
}
