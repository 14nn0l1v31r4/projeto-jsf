import { describe, expect, it, vi } from 'vitest'
import { ApiError, catalogApi, configureApiClient, simulatorApi, subscriptionApi } from './api'

describe('typed API client', () => {
  it('injects Authorization Bearer token and Idempotency-Key header on checkout', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          subscriptionId: 'sub-1',
          catalogId: 'cat-1',
          catalogCode: 'COFFEE_ROAST',
          invoiceId: 'inv-1',
          paymentId: 'pay-1',
          externalTxId: 'tx-1',
          provider: 'SIMULATED_HTTP',
          method: 'PIX',
          status: 'PENDING',
          subtotalCents: 5990,
          discountCents: 599,
          totalCents: 5391,
          qrCode: '000201PIX',
          checkoutUrl: 'https://pay.boxclube.test/tx-1',
          expiresAt: '2026-11-30T00:00:00Z',
        }),
        { status: 201, headers: { 'Content-Type': 'application/json' } },
      ),
    )
    vi.stubGlobal('fetch', fetchMock)

    configureApiClient({ getToken: () => 'jwt-token-123' })

    const result = await subscriptionApi.checkout(
      {
        catalogCode: 'COFFEE_ROAST',
        planCode: 'ESSENTIAL',
        billingCycle: 'MONTHLY',
        itemIds: ['item-1'],
        couponCode: 'BEMVINDO10',
        paymentMethod: 'PIX',
      },
      'idem-key-001',
    )

    expect(result.paymentId).toBe('pay-1')
    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe('/api/v1/subscriptions/checkout')
    const headers = new Headers(init.headers)
    expect(headers.get('Authorization')).toBe('Bearer jwt-token-123')
    expect(headers.get('Idempotency-Key')).toBe('idem-key-001')
    expect(headers.get('Content-Type')).toBe('application/json')
  })

  it('parses RFC 7807 ProblemDetail errors with field-level map into ApiError', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          title: 'Business Rule Violation',
          status: 422,
          detail: 'Cupom expirado.',
          errors: { couponCode: 'Expirado' },
        }),
        { status: 422, headers: { 'Content-Type': 'application/problem+json' } },
      ),
    )
    vi.stubGlobal('fetch', fetchMock)
    configureApiClient({ getToken: () => 'jwt-token-123' })

    await expect(
      subscriptionApi.checkout(
        {
          catalogCode: 'COFFEE_ROAST',
          planCode: 'ESSENTIAL',
          billingCycle: 'MONTHLY',
          itemIds: ['item-1'],
          couponCode: 'EXPIRADO50',
          paymentMethod: 'PIX',
        },
        'idem-key-002',
      ),
    ).rejects.toMatchObject({
      name: 'ApiError',
      status: 422,
      title: 'Business Rule Violation',
      detail: 'Cupom expirado.',
      fieldErrors: { couponCode: 'Expirado' },
    } satisfies Partial<ApiError>)
  })

  it('triggers onUnauthorized when an authenticated request returns 401', async () => {
    const onUnauthorized = vi.fn()
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ title: 'Unauthorized', status: 401, detail: 'Token expirado.' }), {
        status: 401,
        headers: { 'Content-Type': 'application/problem+json' },
      }),
    )
    vi.stubGlobal('fetch', fetchMock)
    configureApiClient({ getToken: () => 'expired-jwt', onUnauthorized })

    await expect(subscriptionApi.listMine()).rejects.toBeInstanceOf(ApiError)
    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })

  it('encodes catalogCode query param and supports 202 empty body from dev simulator', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(JSON.stringify([]), { status: 200, headers: { 'Content-Type': 'application/json' } }),
      )
      .mockResolvedValueOnce(new Response(null, { status: 202 }))
    vi.stubGlobal('fetch', fetchMock)
    configureApiClient({ getToken: () => null })

    await catalogApi.listItems('DESK_STUDIO')
    await simulatorApi.trigger('tx-99', 'PAYMENT_PAID')

    expect((fetchMock.mock.calls[0] as [string])[0]).toBe('/api/v1/catalog/items?catalogCode=DESK_STUDIO')
    expect((fetchMock.mock.calls[1] as [string])[0]).toBe(
      '/api/v1/dev/gateway-simulator/payments/tx-99/trigger',
    )
  })
})
