import { act, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it } from 'vitest'
import { ProtectedRoute } from '../components/layout/ProtectedRoute'
import type { BoxItemResponse, PlanResponse } from '../types/api'
import { AuthProvider, useAuth } from './AuthContext'
import { BoxBuilderProvider, useBoxBuilder } from './BoxBuilderContext'

const PLAN_ESSENTIAL: PlanResponse = {
  id: 'plan-1',
  code: 'ESSENTIAL',
  name: 'Essencial',
  description: '2 itens',
  monthlyPriceCents: 5990,
  annualPriceCents: 61098,
  maxItems: 2,
}

const PLAN_SIGNATURE: PlanResponse = {
  id: 'plan-2',
  code: 'SIGNATURE',
  name: 'Clube',
  description: '4 itens',
  monthlyPriceCents: 9990,
  annualPriceCents: 101898,
  maxItems: 4,
}

const makeItem = (id: string, catalogId = 'cat-1'): BoxItemResponse => ({
  id,
  catalogId,
  sku: `SKU-${id}`,
  name: `Item ${id}`,
  category: 'Graos',
  description: 'Desc',
})

function AuthHarness() {
  const { user, isAuthenticated, setSession, logout } = useAuth()
  return (
    <div>
      <span data-testid="auth-state">{isAuthenticated ? user?.email : 'anon'}</span>
      <button
        type="button"
        onClick={() =>
          setSession({
            accessToken: 'jwt-abc',
            expiresInSeconds: 3600,
            userId: 'u-1',
            name: 'Ian',
            email: 'ian@boxclube.dev',
          })
        }
      >
        Set Session
      </button>
      <button type="button" onClick={logout}>
        Logout
      </button>
    </div>
  )
}

function BuilderHarness() {
  const { catalogCode, planCode, selectedItems, setCatalogCode, selectPlan, toggleItem } = useBoxBuilder()
  return (
    <div>
      <span data-testid="catalog">{catalogCode}</span>
      <span data-testid="plan">{planCode}</span>
      <span data-testid="count">{selectedItems.length}</span>
      <button type="button" onClick={() => setCatalogCode('DESK_STUDIO')}>
        Switch Desk
      </button>
      <button type="button" onClick={() => selectPlan(PLAN_SIGNATURE)}>
        Pick Signature
      </button>
      <button type="button" onClick={() => selectPlan(PLAN_ESSENTIAL)}>
        Pick Essential
      </button>
      <button type="button" onClick={() => toggleItem(makeItem('1'), 4)}>
        Toggle 1
      </button>
      <button type="button" onClick={() => toggleItem(makeItem('2'), 4)}>
        Toggle 2
      </button>
      <button type="button" onClick={() => toggleItem(makeItem('3'), 4)}>
        Toggle 3
      </button>
    </div>
  )
}

describe('AuthContext, BoxBuilderContext and ProtectedRoute', () => {
  beforeEach(() => {
    localStorage.clear()
    sessionStorage.clear()
  })

  it('persists auth session in localStorage and clears it on logout', () => {
    render(
      <AuthProvider>
        <AuthHarness />
      </AuthProvider>,
    )

    expect(screen.getByTestId('auth-state')).toHaveTextContent('anon')
    act(() => {
      screen.getByText('Set Session').click()
    })
    expect(screen.getByTestId('auth-state')).toHaveTextContent('ian@boxclube.dev')
    expect(localStorage.getItem('boxclube.auth.v1')).toContain('jwt-abc')

    act(() => {
      screen.getByText('Logout').click()
    })
    expect(screen.getByTestId('auth-state')).toHaveTextContent('anon')
    expect(localStorage.getItem('boxclube.auth.v1')).toBeNull()
  })

  it('resets selected items when switching catalog and trims excess items when downsizing plan', () => {
    render(
      <BoxBuilderProvider>
        <BuilderHarness />
      </BoxBuilderProvider>,
    )

    act(() => {
      screen.getByText('Pick Signature').click()
      screen.getByText('Toggle 1').click()
      screen.getByText('Toggle 2').click()
      screen.getByText('Toggle 3').click()
    })
    expect(screen.getByTestId('count')).toHaveTextContent('3')

    act(() => {
      screen.getByText('Pick Essential').click()
    })
    expect(screen.getByTestId('count')).toHaveTextContent('2')

    act(() => {
      screen.getByText('Switch Desk').click()
    })
    expect(screen.getByTestId('catalog')).toHaveTextContent('DESK_STUDIO')
    expect(screen.getByTestId('count')).toHaveTextContent('0')
  })

  it('redirects unauthenticated users from ProtectedRoute to /login with redirect query', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/checkout']}>
          <Routes>
            <Route
              path="/checkout"
              element={
                <ProtectedRoute>
                  <div>Private Checkout</div>
                </ProtectedRoute>
              }
            />
            <Route path="/login" element={<div>Login Page</div>} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>,
    )

    expect(screen.getByText('Login Page')).toBeInTheDocument()
    expect(screen.queryByText('Private Checkout')).not.toBeInTheDocument()
  })
})
