import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { paymentApi, simulatorApi } from '../lib/api'
import type { PaymentResponse } from '../types/api'
import { PaymentStatusPage } from './PaymentStatusPage'

const PENDING_PAYMENT: PaymentResponse = {
  id: 'pay-99',
  invoiceId: 'inv-99',
  provider: 'SIMULATED_HTTP',
  externalTxId: 'tx-99',
  method: 'PIX',
  amountCents: 5391,
  status: 'PENDING',
  qrCode: '00020101021226360014br.gov.bcb.pix0114boxclube@pix.test',
  checkoutUrl: 'https://pay.boxclube.test/tx-99',
  expiresAt: '2026-11-30T00:00:00Z',
  createdAt: '2026-11-29T03:00:00Z',
  updatedAt: '2026-11-29T03:00:00Z',
}

const PAID_PAYMENT: PaymentResponse = {
  ...PENDING_PAYMENT,
  status: 'PAID',
  updatedAt: '2026-11-29T03:01:00Z',
}

describe('PaymentStatusPage', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('renders QR Code, triggers dev simulator approval, and transitions status to PAID', async () => {
    const user = userEvent.setup()
    let paid = false

    vi.spyOn(paymentApi, 'getById').mockImplementation(async () =>
      paid ? PAID_PAYMENT : PENDING_PAYMENT,
    )
    const triggerSpy = vi.spyOn(simulatorApi, 'trigger').mockImplementation(async () => {
      paid = true
    })

    render(
      <MemoryRouter initialEntries={['/payments/pay-99']}>
        <Routes>
          <Route path="/payments/:id" element={<PaymentStatusPage pollIntervalMs={50} />} />
          <Route path="/dashboard" element={<div>Dashboard Screen</div>} />
        </Routes>
      </MemoryRouter>,
    )

    expect(await screen.findByText(/Aguardando pagamento/i)).toBeInTheDocument()
    expect(screen.getByText('R$ 53,91')).toBeInTheDocument()
    expect(screen.getByTestId('pix-qrcode')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Aprovar pagamento/i }))
    expect(triggerSpy).toHaveBeenCalledWith('tx-99', 'PAYMENT_PAID')

    await waitFor(() => {
      expect(screen.getByText(/^Pago$/i)).toBeInTheDocument()
    })
    expect(screen.getByRole('link', { name: /Ver minhas assinaturas/i })).toBeInTheDocument()
  })
})
