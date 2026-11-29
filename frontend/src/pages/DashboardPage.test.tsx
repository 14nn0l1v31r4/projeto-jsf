import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { catalogApi, paymentApi, subscriptionApi } from '../lib/api'
import type {
  BoxItemResponse,
  CatalogResponse,
  PaymentResponse,
  PlanResponse,
  SubscriptionDetailsResponse,
} from '../types/api'
import { DashboardPage } from './DashboardPage'

const CATALOGS: CatalogResponse[] = [
  {
    id: 'cat-coffee',
    code: 'COFFEE_ROAST',
    name: 'Torra & Grao',
    tagline: 'Cafes especiais',
    description: 'Microlotes',
  },
  {
    id: 'cat-desk',
    code: 'DESK_STUDIO',
    name: 'Mesa & Foco',
    tagline: 'Escritorio',
    description: 'Papelaria',
  },
  {
    id: 'cat-cacao',
    code: 'GOURMET_CACAO',
    name: 'Cacau & Origem',
    tagline: 'Chocolates',
    description: 'Bean to bar',
  },
]

const PLANS: PlanResponse[] = [
  {
    id: 'p-1',
    code: 'ESSENTIAL',
    name: 'Essencial',
    description: '2 itens',
    monthlyPriceCents: 5990,
    annualPriceCents: 61098,
    maxItems: 2,
  },
  {
    id: 'p-2',
    code: 'SIGNATURE',
    name: 'Clube',
    description: '4 itens',
    monthlyPriceCents: 9990,
    annualPriceCents: 101898,
    maxItems: 4,
  },
]

const COFFEE_ITEMS: BoxItemResponse[] = [
  {
    id: 'i-1',
    catalogId: 'cat-coffee',
    sku: 'CAF-001',
    name: 'Geisha Mantiqueira',
    category: 'Graos',
    description: 'Floral',
  },
  {
    id: 'i-2',
    catalogId: 'cat-coffee',
    sku: 'CAF-002',
    name: 'Bourbon Drip',
    category: 'Drips',
    description: 'Saches',
  },
]

const SUB_COFFEE: SubscriptionDetailsResponse = {
  id: 'sub-coffee',
  status: 'ACTIVE',
  billingCycle: 'MONTHLY',
  catalog: CATALOGS[0],
  plan: PLANS[0],
  items: [COFFEE_ITEMS[0]],
  currentPeriodStart: '2026-11-01T00:00:00Z',
  currentPeriodEnd: '2026-12-01T00:00:00Z',
  canceledAt: null,
  createdAt: '2026-11-01T00:00:00Z',
}

const SUB_DESK: SubscriptionDetailsResponse = {
  id: 'sub-desk',
  status: 'PENDING_PAYMENT',
  billingCycle: 'ANNUAL',
  catalog: CATALOGS[1],
  plan: PLANS[1],
  items: [
    {
      id: 'd-1',
      catalogId: 'cat-desk',
      sku: 'DSK-001',
      name: 'Caderno Pontilhado',
      category: 'Papelaria',
      description: '120g',
    },
  ],
  currentPeriodStart: null,
  currentPeriodEnd: null,
  canceledAt: null,
  createdAt: '2026-11-28T00:00:00Z',
}

const PAYMENTS: PaymentResponse[] = [
  {
    id: 'pay-1',
    invoiceId: 'inv-1',
    provider: 'SIMULATED_HTTP',
    externalTxId: 'tx-100',
    method: 'PIX',
    amountCents: 5990,
    status: 'PAID',
    qrCode: '000201',
    checkoutUrl: 'https://pay.boxclube.test/tx-100',
    expiresAt: '2026-11-02T00:00:00Z',
    createdAt: '2026-11-01T00:00:00Z',
    updatedAt: '2026-11-01T00:05:00Z',
  },
]

describe('DashboardPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
    vi.spyOn(catalogApi, 'listCatalogs').mockResolvedValue(CATALOGS)
    vi.spyOn(catalogApi, 'listPlans').mockResolvedValue(PLANS)
    vi.spyOn(catalogApi, 'listItems').mockResolvedValue(COFFEE_ITEMS)
    vi.spyOn(subscriptionApi, 'listMine').mockResolvedValue([SUB_COFFEE, SUB_DESK])
    vi.spyOn(paymentApi, 'listMine').mockResolvedValue(PAYMENTS)
  })

  it('lists simultaneous multi-catalog subscriptions, supports plan change, cancellation, and payment history', async () => {
    const user = userEvent.setup()

    const changePlanSpy = vi.spyOn(subscriptionApi, 'changePlan').mockResolvedValue({
      ...SUB_COFFEE,
      plan: PLANS[1],
      billingCycle: 'ANNUAL',
      items: COFFEE_ITEMS,
    })

    const cancelSpy = vi.spyOn(subscriptionApi, 'cancel').mockResolvedValue({
      id: 'sub-desk',
      status: 'CANCELED',
      canceledAt: '2026-11-29T03:00:00Z',
    })

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/payments/:id" element={<div>Payment Receipt</div>} />
        </Routes>
      </MemoryRouter>,
    )

    expect(await screen.findByText('Torra & Grao')).toBeInTheDocument()
    expect(screen.getByText('Mesa & Foco')).toBeInTheDocument()
    expect(screen.getByText('tx-100')).toBeInTheDocument()

    // CTA points to unsubscribed catalog GOURMET_CACAO
    const addCatalogLink = screen.getByRole('link', { name: /Assinar outro catálogo/i })
    expect(addCatalogLink).toHaveAttribute('href', '/?catalog=GOURMET_CACAO')

    // Change plan on ACTIVE coffee subscription
    await user.click(screen.getByRole('button', { name: /Trocar plano/i }))
    expect(await screen.findByText('Bourbon Drip')).toBeInTheDocument()
    await user.selectOptions(screen.getByLabelText(/Novo plano/i), 'SIGNATURE')
    await user.selectOptions(screen.getByLabelText(/Novo ciclo/i), 'ANNUAL')
    await user.click(screen.getByRole('button', { name: /Bourbon Drip/i }))
    await user.click(screen.getByRole('button', { name: /Salvar alteracao/i }))

    await waitFor(() => {
      expect(changePlanSpy).toHaveBeenCalledWith('sub-coffee', {
        newPlanCode: 'SIGNATURE',
        newBillingCycle: 'ANNUAL',
        newItemIds: ['i-1', 'i-2'],
      })
    })

    // Cancel PENDING_PAYMENT desk subscription with inline confirmation
    const cancelButtons = screen.getAllByRole('button', { name: /^Cancelar$/i })
    await user.click(cancelButtons[1])
    await user.click(screen.getByRole('button', { name: /Confirmar cancelamento/i }))

    await waitFor(() => {
      expect(cancelSpy).toHaveBeenCalledWith('sub-desk')
    })
  })
})
