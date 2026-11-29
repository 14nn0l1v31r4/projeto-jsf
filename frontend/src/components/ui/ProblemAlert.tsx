import { AlertCircle } from 'lucide-react'
import { ApiError } from '../../lib/api'

interface ProblemAlertProps {
  error: unknown
  className?: string
}

export function ProblemAlert({ error, className = '' }: ProblemAlertProps) {
  if (!error) return null

  const isApi = error instanceof ApiError
  const detail = isApi
    ? error.detail
    : error instanceof Error
      ? error.message
      : 'Não foi possível concluir a operação.'
  const fieldErrors = isApi && error.fieldErrors ? Object.entries(error.fieldErrors) : []

  return (
    <div
      role="alert"
      className={`rounded-xl border border-[rgba(248,113,113,0.32)] bg-[var(--error-soft)] px-4 py-3 text-sm text-[var(--ink-primary)] ${className}`}
    >
      <div className="flex items-start gap-2.5">
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[var(--error-coral)]" aria-hidden="true" />
        <div className="space-y-1">
          <p className="font-medium text-[var(--error-coral)]">{detail}</p>
          {fieldErrors.length > 0 && (
            <ul className="mt-1.5 list-disc space-y-0.5 pl-4 text-xs text-[var(--ink-secondary)]">
              {fieldErrors.map(([field, message]) => (
                <li key={field}>
                  <span className="font-mono-tabular text-[var(--ink-primary)]">{field}</span>: {message}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  )
}
