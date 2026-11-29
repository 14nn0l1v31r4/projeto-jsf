import { MotionConfig } from 'motion/react'
import { BrowserRouter, Link, Route, Routes } from 'react-router-dom'
import { AppShell } from './components/layout/AppShell'
import { ProtectedRoute } from './components/layout/ProtectedRoute'
import { AuthProvider } from './context/AuthContext'
import { BoxBuilderProvider } from './context/BoxBuilderContext'
import { AuthPage } from './pages/AuthPage'
import { CatalogPage } from './pages/CatalogPage'
import { CheckoutPage } from './pages/CheckoutPage'
import { DashboardPage } from './pages/DashboardPage'
import { PaymentStatusPage } from './pages/PaymentStatusPage'

function NotFoundPage() {
  return (
    <div className="mx-auto max-w-md py-16 text-center">
      <div className="surface-card space-y-4 p-8">
        <span className="font-mono-tabular text-xs uppercase tracking-[0.14em] text-[var(--copper)]">
          404
        </span>
        <h1 className="text-2xl font-bold text-[var(--ink-primary)]">Pagina nao encontrada</h1>
        <p className="text-sm text-[var(--ink-secondary)]">
          O endereco acessado nao existe no BoxClube.
        </p>
        <Link
          to="/"
          className="inline-flex rounded-xl bg-[var(--copper)] px-4 py-2 text-sm font-semibold text-[#0E100F] hover:bg-[var(--copper-hover)]"
        >
          Voltar para os catalogos
        </Link>
      </div>
    </div>
  )
}

export default function App() {
  return (
    <MotionConfig reducedMotion="user">
      <AuthProvider>
        <BoxBuilderProvider>
          <BrowserRouter>
            <AppShell>
              <Routes>
                <Route path="/" element={<CatalogPage />} />
                <Route path="/login" element={<AuthPage mode="login" />} />
                <Route path="/register" element={<AuthPage mode="register" />} />
                <Route
                  path="/checkout"
                  element={
                    <ProtectedRoute>
                      <CheckoutPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/payments/:id"
                  element={
                    <ProtectedRoute>
                      <PaymentStatusPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/dashboard"
                  element={
                    <ProtectedRoute>
                      <DashboardPage />
                    </ProtectedRoute>
                  }
                />
                <Route path="*" element={<NotFoundPage />} />
              </Routes>
            </AppShell>
          </BrowserRouter>
        </BoxBuilderProvider>
      </AuthProvider>
    </MotionConfig>
  )
}
