import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../context/AuthContext'
import { BoxBuilderProvider } from '../context/BoxBuilderContext'
import { ApiError, subscriptionApi } from '../lib/api'
import { CheckoutPage } from './CheckoutPage'

function seedBuilderSession() {
  sessionStorage.setItem(
    'boxclube.builder.v1',
    JSON.stringify({
      catalogCode: 'DESK_STUDIO',
      catalog: {
        id: 'cat-desk',
        code: 'DESK_STUDIO',
        name: 'Mesa & Foco',
        tagline: 'Papelaria tecnica',
        description: 'Itens de bancada',
      },
      planCode: 'ESSENTIAL',
      plan: {
        id: 'p-1',
        code: 'ESSENTIAL',
        name: 'Essencial',
        description: '2 itens',
        monthlyPriceCents: 5990,
        annualPriceCents: 61098,
        maxItems: 2,
      },
      billingCycle: 'MONTHLY',
      selectedItems: [
        {
          id: 'd-1',
          catalogId: 'cat-desk',
          sku: 'DSK-001',
          name: 'Caderno Pontilhado 120g',
          category: 'Papelaria',
          description: 'Folhas marfim',
        },
      ],
    }),
  )
}

function renderCheckout() {
  return render(
    <AuthProvider>
      <BoxBuilderProvider>
        <MemoryRouter initialEntries={['/checkout']}>
          <Routes>
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/payments/:id" element={<div>Payment Receipt Screen</div>} />
          </Routes>
        </MemoryRouter>
      </BoxBuilderProvider>
    </AuthProvider>,
  )
}

describe('CheckoutPage', () => {
  beforeEach(() => {
    localStorage.clear()
    sessionStorage.clear()
    seedBuilderSession()
  })

  it('shows ProblemDetail 422 error for expired coupon and submits successfully with Idempotency-Key', async () => {
    const user = userEvent.setup()
    const checkoutSpy = vi
      .spyOn(subscriptionApi, 'checkout')
      .mockRejectedValueOnce(
        new ApiError({ title: 'Business Rule Violation', status: 422, detail: 'Cupom expirado.' }, 422),
      )
      .mockResolvedValueOnce({
        subscriptionId: 'sub-1',
        catalogId: 'cat-desk',
        catalogCode: 'DESK_STUDIO',
        invoiceId: 'inv-1',
        paymentId: 'pay-99',
        externalTxId: 'tx-99',
        provider: 'SIMULATED_HTTP',
        method: 'PIX',
        status: 'PENDING',
        subtotalCents: 5990,
        discountCents: 599,
        totalCents: 5391,
        qrCode: '000201PIX',
        checkoutUrl: 'https://pay.boxclube.test/tx-99',
        expiresAt: '2026-11-30T00:00:00Z',
      })

    renderCheckout()

    expect(screen.getByText('Mesa & Foco')).toBeInTheDocument()
    expect(screen.getByText('Caderno Pontilhado 120g')).toBeInTheDocument()

    const couponInput = screen.getByLabelText(/Cupom de desconto/i)
    await user.type(couponInput, 'EXPIRADO50')
    await user.click(screen.getByRole('button', { name: /Confirmar e gerar pagamento/i }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Cupom expirado.')

    await user.clear(couponInput)
    await user.type(couponInput, 'BEMVINDO10')
    await user.click(screen.getByRole('button', { name: /Confirmar e gerar pagamento/i }))

    await waitFor(() => {
      expect(screen.getByText('Payment Receipt Screen')).toBeInTheDocument()
    })

    expect(checkoutSpy).toHaveBeenCalledTimes(2)
    const [payload, idempotencyKey] = checkoutSpy.mock.calls[1]
    expect(payload.catalogCode).toBe('DESK_STUDIO')
    expect(payload.couponCode).toBe('BEMVINDO10')
    expect(idempotencyKey).toMatch(/^box-/)
  })
})
