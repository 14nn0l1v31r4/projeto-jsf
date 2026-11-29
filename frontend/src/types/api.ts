export type BillingCycle = 'MONTHLY' | 'ANNUAL'
export type PaymentMethod = 'PIX' | 'CARD'
export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'EXPIRED'
export type SubscriptionStatus = 'PENDING_PAYMENT' | 'ACTIVE' | 'PAST_DUE' | 'CANCELED'
export type SimulatorEventType = 'PAYMENT_PAID' | 'PAYMENT_FAILED' | 'PAYMENT_EXPIRED'

export interface RegisterRequest {
  name: string
  email: string
  password: string
  cpf: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface AuthResponse {
  accessToken: string
  expiresInSeconds: number
  userId: string
  name: string
  email: string
}

export interface CatalogResponse {
  id: string
  code: string
  name: string
  tagline: string
  description: string
}

export interface PlanResponse {
  id: string
  code: string
  name: string
  description: string
  monthlyPriceCents: number
  annualPriceCents: number
  maxItems: number
}

export interface BoxItemResponse {
  id: string
  catalogId: string
  sku: string
  name: string
  category: string
  description: string
}

export interface CheckoutRequest {
  catalogCode: string
  planCode: string
  billingCycle: BillingCycle
  itemIds: string[]
  couponCode?: string
  paymentMethod: PaymentMethod
}

export interface CheckoutResponse {
  subscriptionId: string
  catalogId: string
  catalogCode: string
  invoiceId: string
  paymentId: string
  externalTxId: string
  provider: string
  method: PaymentMethod
  status: PaymentStatus
  subtotalCents: number
  discountCents: number
  totalCents: number
  qrCode: string | null
  checkoutUrl: string | null
  expiresAt: string | null
}

export interface SubscriptionDetailsResponse {
  id: string
  status: SubscriptionStatus
  billingCycle: BillingCycle
  catalog: CatalogResponse
  plan: PlanResponse
  items: BoxItemResponse[]
  currentPeriodStart: string | null
  currentPeriodEnd: string | null
  canceledAt: string | null
  createdAt: string
}

export interface SubscriptionStatusResponse {
  id: string
  status: SubscriptionStatus
  canceledAt: string | null
}

export interface ChangePlanRequest {
  newPlanCode: string
  newBillingCycle: BillingCycle
  newItemIds: string[]
}

export interface PaymentResponse {
  id: string
  invoiceId: string
  provider: string
  externalTxId: string
  method: PaymentMethod
  amountCents: number
  status: PaymentStatus
  qrCode: string | null
  checkoutUrl: string | null
  expiresAt: string | null
  createdAt: string
  updatedAt: string
}

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  errors?: Record<string, string>
}
