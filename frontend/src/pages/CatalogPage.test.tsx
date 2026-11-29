import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../context/AuthContext'
import { BoxBuilderProvider } from '../context/BoxBuilderContext'
import { catalogApi } from '../lib/api'
import type { BoxItemResponse, CatalogResponse, PlanResponse } from '../types/api'
import { CatalogPage } from './CatalogPage'

const MOCK_CATALOGS: CatalogResponse[] = [
  {
    id: 'cat-coffee',
    code: 'COFFEE_ROAST',
    name: 'Torra & Grao',
    tagline: 'Microlotes especiais e metodos filtrados',
    description: 'Cafes de origem unica torrados semanalmente.',
  },
  {
    id: 'cat-desk',
    code: 'DESK_STUDIO',
    name: 'Mesa & Foco',
    tagline: 'Papelaria tecnica e ergonomia de bancada',
    description: 'Curadoria de itens essenciais para foco profundo.',
  },
]

const MOCK_PLANS: PlanResponse[] = [
  {
    id: 'p-1',
    code: 'ESSENTIAL',
    name: 'Essencial',
    description: '2 itens por ciclo',
    monthlyPriceCents: 5990,
    annualPriceCents: 61098,
    maxItems: 2,
  },
  {
    id: 'p-2',
    code: 'SIGNATURE',
    name: 'Clube',
    description: '4 itens por ciclo',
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
    name: 'Geisha Serra da Mantiqueira',
    category: 'Graos',
    description: 'Notas florais e jasmin.',
  },
  {
    id: 'i-2',
    catalogId: 'cat-coffee',
    sku: 'CAF-002',
    name: 'Bourbon Amarelo Drip',
    category: 'Drips',
    description: '10 saches individuais.',
  },
  {
    id: 'i-3',
    catalogId: 'cat-coffee',
    sku: 'CAF-003',
    name: 'Filtros V60 02',
    category: 'Acessorios',
    description: 'Pacote com 40 unidades.',
  },
]

const DESK_ITEMS: BoxItemResponse[] = [
  {
    id: 'd-1',
    catalogId: 'cat-desk',
    sku: 'DSK-001',
    name: 'Caderno Pontilhado 120g',
    category: 'Papelaria',
    description: 'Folhas marfim sem sangramento.',
  },
]

function renderCatalog(initialEntry = '/') {
  return render(
    <AuthProvider>
      <BoxBuilderProvider>
        <MemoryRouter initialEntries={[initialEntry]}>
          <Routes>
            <Route path="/" element={<CatalogPage />} />
            <Route path="/checkout" element={<div>Checkout Destination</div>} />
          </Routes>
        </MemoryRouter>
      </BoxBuilderProvider>
    </AuthProvider>,
  )
}

describe('CatalogPage & LiveBoxTray', () => {
  beforeEach(() => {
    localStorage.clear()
    sessionStorage.clear()
    vi.spyOn(catalogApi, 'listCatalogs').mockResolvedValue(MOCK_CATALOGS)
    vi.spyOn(catalogApi, 'listPlans').mockResolvedValue(MOCK_PLANS)
    vi.spyOn(catalogApi, 'listItems').mockImplementation(async (code?: string) =>
      code === 'DESK_STUDIO' ? DESK_ITEMS : COFFEE_ITEMS,
    )
  })

  it('loads catalogs, switches catalogs clearing previous tray, enforces maxItems quota, and navigates to checkout', async () => {
    const user = userEvent.setup()
    renderCatalog('/')

    expect(await screen.findByText('Geisha Serra da Mantiqueira')).toBeInTheDocument()

    // Select Essential plan (max 2 items)
    await user.click(screen.getByRole('button', { name: /Essencial/i }))

    // Pick 2 items -> fills 2/2 slots and disables 3rd item addition
    await user.click(screen.getByRole('button', { name: /Geisha Serra da Mantiqueira/i }))
    await user.click(screen.getByRole('button', { name: /Bourbon Amarelo Drip/i }))

    expect(screen.getByTestId('tray-counter')).toHaveTextContent('2/2')
    const thirdItemButton = screen.getByRole('button', { name: /Filtros V60 02/i })
    expect(thirdItemButton).toBeDisabled()

    // Switch to Annual billing cycle
    await user.click(screen.getByRole('button', { name: /Anual/i }))
    expect(screen.getByTestId('tray-total')).toHaveTextContent('R$ 610,98')

    // Switch to DESK_STUDIO catalog -> loads new items and clears coffee items
    await user.click(screen.getByRole('tab', { name: /Mesa & Foco/i }))
    expect(await screen.findByText('Caderno Pontilhado 120g')).toBeInTheDocument()
    expect(screen.getByTestId('tray-counter')).toHaveTextContent('0/2')

    // Add desk item and proceed to checkout
    await user.click(screen.getByRole('button', { name: /Caderno Pontilhado 120g/i }))
    await user.click(screen.getByRole('button', { name: /Ir para o Checkout/i }))

    await waitFor(() => {
      expect(screen.getByText('Checkout Destination')).toBeInTheDocument()
    })
  })
})
