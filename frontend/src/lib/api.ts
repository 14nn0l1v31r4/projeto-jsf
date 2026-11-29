import type {
  AuthResponse,
  BoxItemResponse,
  CatalogResponse,
  ChangePlanRequest,
  CheckoutRequest,
  CheckoutResponse,
  LoginRequest,
  PaymentResponse,
  PlanResponse,
  ProblemDetail,
  RegisterRequest,
  SimulatorEventType,
  SubscriptionDetailsResponse,
  SubscriptionStatusResponse,
} from '../types/api'

export class ApiError extends Error {
  readonly status: number
  readonly title: string
  readonly detail: string
  readonly fieldErrors?: Record<string, string>

  constructor(problem: ProblemDetail, fallbackStatus: number) {
    const detail = problem.detail ?? problem.title ?? `Erro HTTP ${fallbackStatus}`
    super(detail)
    this.name = 'ApiError'
    this.status = problem.status ?? fallbackStatus
    this.title = problem.title ?? 'Request Failed'
    this.detail = detail
    this.fieldErrors = problem.errors
  }
}

interface ApiClientConfig {
  baseUrl?: string
  getToken?: () => string | null
  onUnauthorized?: () => void
}

let clientConfig: ApiClientConfig = {
  baseUrl: import.meta.env.VITE_API_BASE_URL ?? '',
  getToken: () => null,
}

export function configureApiClient(next: ApiClientConfig): void {
  clientConfig = {
    ...clientConfig,
    ...next,
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE'
  body?: unknown
  auth?: boolean
  headers?: Record<string, string>
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, auth = false, headers = {} } = options
  const baseUrl = (clientConfig.baseUrl ?? '').replace(/\/$/, '')
  const reqHeaders = new Headers({ Accept: 'application/json, application/problem+json' })

  for (const [key, value] of Object.entries(headers)) {
    reqHeaders.set(key, value)
  }

  if (body !== undefined) {
    reqHeaders.set('Content-Type', 'application/json')
  }

  if (auth) {
    const token = clientConfig.getToken?.()
    if (token) {
      reqHeaders.set('Authorization', `Bearer ${token}`)
    }
  }

  let response: Response
  try {
    response = await fetch(`${baseUrl}${path}`, {
      method,
      headers: reqHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(
      {
        status: 0,
        title: 'Network Error',
        detail: 'Não foi possível carregar os dados no momento. Tente novamente em instantes.',
      },
      0,
    )
  }

  if (!response.ok) {
    let problem: ProblemDetail = {}
    const contentType = response.headers.get('content-type') ?? ''
    if (contentType.includes('json')) {
      try {
        problem = (await response.json()) as ProblemDetail
      } catch {
        problem = {}
      }
    }
    if (response.status === 401 && auth) {
      clientConfig.onUnauthorized?.()
    }
    throw new ApiError(problem, response.status)
  }

  if (response.status === 202 || response.status === 204) {
    return undefined as T
  }

  const text = await response.text()
  if (!text) {
    return undefined as T
  }
  return JSON.parse(text) as T
}

export const authApi = {
  register(payload: RegisterRequest): Promise<AuthResponse> {
    return request<AuthResponse>('/api/v1/auth/register', { method: 'POST', body: payload })
  },
  login(payload: LoginRequest): Promise<AuthResponse> {
    return request<AuthResponse>('/api/v1/auth/login', { method: 'POST', body: payload })
  },
}

export const catalogApi = {
  listCatalogs(): Promise<CatalogResponse[]> {
    return request<CatalogResponse[]>('/api/v1/catalog/catalogs')
  },
  listPlans(): Promise<PlanResponse[]> {
    return request<PlanResponse[]>('/api/v1/catalog/plans')
  },
  listItems(catalogCode?: string): Promise<BoxItemResponse[]> {
    const query = catalogCode ? `?catalogCode=${encodeURIComponent(catalogCode)}` : ''
    return request<BoxItemResponse[]>(`/api/v1/catalog/items${query}`)
  },
}

export const subscriptionApi = {
  checkout(payload: CheckoutRequest, idempotencyKey: string): Promise<CheckoutResponse> {
    return request<CheckoutResponse>('/api/v1/subscriptions/checkout', {
      method: 'POST',
      auth: true,
      headers: { 'Idempotency-Key': idempotencyKey },
      body: payload,
    })
  },
  listMine(): Promise<SubscriptionDetailsResponse[]> {
    return request<SubscriptionDetailsResponse[]>('/api/v1/subscriptions', { auth: true })
  },
  getPrimary(): Promise<SubscriptionDetailsResponse> {
    return request<SubscriptionDetailsResponse>('/api/v1/subscriptions/me', { auth: true })
  },
  changePlan(subscriptionId: string, payload: ChangePlanRequest): Promise<SubscriptionDetailsResponse> {
    return request<SubscriptionDetailsResponse>(`/api/v1/subscriptions/${subscriptionId}/plan`, {
      method: 'PATCH',
      auth: true,
      body: payload,
    })
  },
  cancel(subscriptionId: string): Promise<SubscriptionStatusResponse> {
    return request<SubscriptionStatusResponse>(`/api/v1/subscriptions/${subscriptionId}/cancel`, {
      method: 'POST',
      auth: true,
    })
  },
}

export const paymentApi = {
  getById(paymentId: string): Promise<PaymentResponse> {
    return request<PaymentResponse>(`/api/v1/payments/${paymentId}`, { auth: true })
  },
  listMine(): Promise<PaymentResponse[]> {
    return request<PaymentResponse[]>('/api/v1/payments', { auth: true })
  },
}

export const simulatorApi = {
  trigger(externalTxId: string, eventType: SimulatorEventType): Promise<void> {
    return request<void>(
      `/api/v1/dev/gateway-simulator/payments/${encodeURIComponent(externalTxId)}/trigger`,
      {
        method: 'POST',
        body: { eventType },
      },
    )
  },
}
