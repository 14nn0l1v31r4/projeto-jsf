import { ArrowRight, KeyRound, Mail, UserRound } from 'lucide-react'
import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { ProblemAlert } from '../components/ui/ProblemAlert'
import { useAuth } from '../context/AuthContext'
import { authApi } from '../lib/api'
import { formatCpf, getUtf8ByteLength, isValidCpf, stripDigits } from '../lib/format'

interface AuthPageProps {
  mode: 'login' | 'register'
}

interface ValidationErrors {
  name?: string
  email?: string
  cpf?: string
  password?: string
}

export function AuthPage({ mode }: AuthPageProps) {
  const isRegister = mode === 'register'
  const { setSession } = useAuth()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const redirectParam = searchParams.get('redirect')
  const safeRedirect =
    redirectParam && redirectParam.startsWith('/') && !redirectParam.startsWith('//')
      ? redirectParam
      : '/dashboard'

  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [cpf, setCpf] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState<ValidationErrors>({})
  const [apiError, setApiError] = useState<unknown>(null)
  const [submitting, setSubmitting] = useState(false)

  const validate = (): ValidationErrors => {
    const errors: ValidationErrors = {}
    if (isRegister && name.trim().length < 2) {
      errors.name = 'Informe seu nome completo.'
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      errors.email = 'Informe um e-mail válido.'
    }
    if (isRegister && !isValidCpf(cpf)) {
      errors.cpf = 'CPF inválido. Confira os 11 dígitos.'
    }
    const pwdBytes = getUtf8ByteLength(password)
    if (isRegister) {
      if (pwdBytes < 8) {
        errors.password = 'A senha deve ter pelo menos 8 caracteres.'
      } else if (pwdBytes > 72) {
        errors.password = 'A senha excede o tamanho máximo permitido.'
      }
    } else if (pwdBytes === 0) {
      errors.password = 'Informe sua senha.'
    }
    return errors
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setApiError(null)
    const errors = validate()
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) return

    setSubmitting(true)
    try {
      const response = isRegister
        ? await authApi.register({
            name: name.trim(),
            email: email.trim().toLowerCase(),
            cpf: stripDigits(cpf),
            password,
          })
        : await authApi.login({
            email: email.trim().toLowerCase(),
            password,
          })
      setSession(response)
      navigate(safeRedirect, { replace: true })
    } catch (err) {
      setApiError(err)
    } finally {
      setSubmitting(false)
    }
  }

  const switchQuery = redirectParam ? `?redirect=${encodeURIComponent(redirectParam)}` : ''

  return (
    <div className="mx-auto grid max-w-4xl grid-cols-1 items-start gap-8 py-4 md:grid-cols-[1fr_420px]">
      <section className="space-y-4 md:pt-4">
        <span className="font-mono-tabular text-[11px] uppercase tracking-[0.14em] text-[var(--copper)]">
          Área do assinante
        </span>
        <h1 className="text-3xl font-bold tracking-[-0.03em] text-[var(--ink-primary)] sm:text-4xl">
          {isRegister ? 'Crie sua conta no clube.' : 'Entre para gerenciar suas caixas.'}
        </h1>
        <p className="text-sm text-[var(--ink-secondary)]">
          Sua seleção de itens fica salva enquanto você entra ou cria sua conta. Depois é só
          finalizar o pedido e acompanhar suas entregas no painel.
        </p>
      </section>

      <section className="surface-card p-6">
        <div className="mb-5 flex rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] p-1">
          <Link
            to={`/login${switchQuery}`}
            className={`flex-1 rounded-lg py-2 text-center text-xs font-medium transition-colors ${
              !isRegister
                ? 'bg-[var(--surface-2)] text-[var(--ink-primary)] border border-[var(--border-strong)]'
                : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
            }`}
          >
            Entrar
          </Link>
          <Link
            to={`/register${switchQuery}`}
            className={`flex-1 rounded-lg py-2 text-center text-xs font-medium transition-colors ${
              isRegister
                ? 'bg-[var(--surface-2)] text-[var(--ink-primary)] border border-[var(--border-strong)]'
                : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
            }`}
          >
            Criar conta
          </Link>
        </div>

        <form onSubmit={handleSubmit} noValidate className="space-y-4">
          {Boolean(apiError) && <ProblemAlert error={apiError} />}

          {isRegister && (
            <div className="space-y-1.5">
              <label htmlFor="auth-name" className="block text-xs font-medium text-[var(--ink-secondary)]">
                Nome completo
              </label>
              <div className="relative">
                <UserRound
                  className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--ink-tertiary)]"
                  aria-hidden="true"
                />
                <input
                  id="auth-name"
                  type="text"
                  autoComplete="name"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Ana Clara Silva"
                  className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] py-2.5 pl-9 pr-3 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-muted)] focus:border-[var(--border-copper)]"
                />
              </div>
              {fieldErrors.name && (
                <p className="text-xs text-[var(--error-coral)]">{fieldErrors.name}</p>
              )}
            </div>
          )}

          <div className="space-y-1.5">
            <label htmlFor="auth-email" className="block text-xs font-medium text-[var(--ink-secondary)]">
              E-mail
            </label>
            <div className="relative">
              <Mail
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--ink-tertiary)]"
                aria-hidden="true"
              />
              <input
                id="auth-email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="voce@exemplo.com"
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] py-2.5 pl-9 pr-3 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-muted)] focus:border-[var(--border-copper)]"
              />
            </div>
            {fieldErrors.email && (
              <p className="text-xs text-[var(--error-coral)]">{fieldErrors.email}</p>
            )}
          </div>

          {isRegister && (
            <div className="space-y-1.5">
              <label htmlFor="auth-cpf" className="block text-xs font-medium text-[var(--ink-secondary)]">
                CPF
              </label>
              <input
                id="auth-cpf"
                type="text"
                inputMode="numeric"
                value={cpf}
                onChange={(e) => setCpf(formatCpf(e.target.value))}
                placeholder="000.000.000-00"
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] px-3.5 py-2.5 font-mono-tabular text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-muted)] focus:border-[var(--border-copper)]"
              />
              {fieldErrors.cpf && (
                <p className="text-xs text-[var(--error-coral)]">{fieldErrors.cpf}</p>
              )}
            </div>
          )}

          <div className="space-y-1.5">
            <label
              htmlFor="auth-password"
              className="block text-xs font-medium text-[var(--ink-secondary)]"
            >
              Senha
            </label>
            <div className="relative">
              <KeyRound
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--ink-tertiary)]"
                aria-hidden="true"
              />
              <input
                id="auth-password"
                type="password"
                autoComplete={isRegister ? 'new-password' : 'current-password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Mínimo 8 caracteres"
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--tray-inset)] py-2.5 pl-9 pr-3 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-muted)] focus:border-[var(--border-copper)]"
              />
            </div>
            {fieldErrors.password && (
              <p className="text-xs text-[var(--error-coral)]">{fieldErrors.password}</p>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="mt-2 flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--copper)] px-4 py-3 text-sm font-semibold text-[#0E100F] transition-all duration-150 hover:bg-[var(--copper-hover)] active:scale-[0.98] disabled:opacity-50"
          >
            {submitting
              ? 'Processando...'
              : isRegister
                ? 'Criar conta e continuar'
                : 'Entrar na conta'}
            <ArrowRight className="h-4 w-4" aria-hidden="true" />
          </button>
        </form>
      </section>
    </div>
  )
}
