import { expect, test } from '@playwright/test'

function uniqueEmail(prefix: string): string {
  return `${prefix}-${Date.now()}-${Math.floor(Math.random() * 10_000)}@boxclube.dev`
}

test.describe('BoxClube Full Stack E2E', () => {
  test('registers user, subscribes to Desk & Studio with BEMVINDO10, approves payment, and manages simultaneous multi-catalog subscriptions', async ({
    page,
  }) => {
    const email = uniqueEmail('e2e-full')

    // 1. Open catalog workbench and verify all 3 seeded catalogs load from PostgreSQL
    await page.goto('/')
    await expect(page.getByRole('tab', { name: /Torra & Origem/i })).toBeVisible()
    await expect(page.getByRole('tab', { name: /Desk & Studio/i })).toBeVisible()
    await expect(page.getByRole('tab', { name: /Gourmet & Cacau/i })).toBeVisible()

    // 2. Switch to Desk & Studio, pick Essencial (2 items), fill 2/2 slots
    await page.getByRole('tab', { name: /Desk & Studio/i }).click()
    await expect(page.getByText('Caderno Pontilhado A5 120g')).toBeVisible()

    await page.getByRole('button', { name: /Essencial/i }).click()
    await page.getByRole('button', { name: /Caderno Pontilhado A5 120g/i }).click()
    await page.getByRole('button', { name: /Caneta Gel Aluminio Fosco 0\.5mm/i }).click()
    await expect(page.getByTestId('tray-counter')).toHaveText('2/2 itens')

    // 3. Proceed to Checkout -> redirected to Login -> switch to Register preserving redirect
    await page.getByRole('button', { name: /Ir para o Checkout/i }).click()
    await expect(page).toHaveURL(/\/login\?redirect=%2Fcheckout/)

    await page.locator('main').getByRole('link', { name: /Criar conta/i }).click()
    await expect(page).toHaveURL(/\/register\?redirect=%2Fcheckout/)

    await page.getByLabel(/Nome completo/i).fill('Cliente E2E BoxClube')
    await page.getByLabel(/E-mail/i).fill(email)
    await page.getByLabel(/CPF/i).fill('52998224725')
    await page.getByLabel(/Senha/i).fill('SenhaForte123')
    await page.getByRole('button', { name: /Criar conta e continuar/i }).click()

    // 4. Arrives on Checkout with Desk & Studio box preserved -> test expired coupon error first
    await expect(page).toHaveURL(/\/checkout/)
    await expect(page.getByText('Desk & Studio')).toBeVisible()
    await expect(page.getByText('Caderno Pontilhado A5 120g')).toBeVisible()

    const couponInput = page.getByLabel(/Cupom de desconto/i)
    await couponInput.fill('EXPIRADO50')
    await page.getByRole('button', { name: /Confirmar e gerar pagamento/i }).click()
    await expect(page.getByRole('alert')).toContainText(/expirado/i)

    // 5. Apply valid coupon BEMVINDO10 and complete checkout -> lands on Payment Receipt
    await couponInput.fill('BEMVINDO10')
    await page.getByRole('button', { name: /Confirmar e gerar pagamento/i }).click()

    await expect(page).toHaveURL(/\/payments\/[0-9a-f-]+/)
    await expect(page.getByTestId('pix-qrcode')).toBeVisible()
    await expect(page.getByText('R$ 53,91')).toBeVisible()
    await expect(page.getByText(/Aguardando pagamento/i)).toBeVisible()

    // 6. Trigger dev simulator approval -> transitions through RabbitMQ to PAID automatically
    await page.getByRole('button', { name: /Aprovar pagamento/i }).click()
    await expect(page.locator('[data-status="PAID"]')).toBeVisible()

    // 7. Navigate to Dashboard and verify Desk & Studio subscription is ACTIVE
    await page.getByRole('link', { name: /Ver minhas assinaturas/i }).click()
    await expect(page).toHaveURL(/\/dashboard/)
    await expect(page.getByRole('heading', { name: 'Desk & Studio' })).toBeVisible()
    await expect(page.locator('[data-status="ACTIVE"]')).toHaveCount(1)

    // 8. Subscribe simultaneously to a second catalog via Dashboard CTA
    await page.getByRole('link', { name: /Assinar outro catálogo/i }).click()
    await expect(page).toHaveURL(/\/\?catalog=/)
    await page.getByRole('tab', { name: /Gourmet & Cacau/i }).click()
    await expect(page.getByText('Chocolate Bean-to-Bar 70% Bahia')).toBeVisible()
    await page.getByRole('button', { name: /Essencial/i }).click()
    await page.getByRole('button', { name: /Chocolate Bean-to-Bar 70% Bahia/i }).click()
    await page.getByRole('button', { name: /Ir para o Checkout/i }).click()

    await expect(page).toHaveURL(/\/checkout/)
    await page.getByRole('button', { name: /Confirmar e gerar pagamento/i }).click()
    await expect(page).toHaveURL(/\/payments\/[0-9a-f-]+/)
    await page.getByRole('button', { name: /Aprovar pagamento/i }).click()
    await expect(page.locator('[data-status="PAID"]')).toBeVisible()

    // 9. Dashboard now shows 2 simultaneous ACTIVE subscriptions across different catalogs
    await page.getByRole('link', { name: /Ver minhas assinaturas/i }).click()
    await expect(page.getByRole('heading', { name: 'Desk & Studio' })).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Gourmet & Cacau' })).toBeVisible()
    await expect(page.locator('[data-status="ACTIVE"]')).toHaveCount(2)

    // 10. Cancel one subscription with inline confirmation and verify CANCELED badge
    await page.getByRole('button', { name: /^Cancelar$/i }).first().click()
    await page.getByRole('button', { name: /Confirmar cancelamento/i }).click()
    await expect(page.locator('[data-status="CANCELED"]')).toHaveCount(1)
    await expect(page.locator('[data-status="ACTIVE"]')).toHaveCount(1)
  })
})
