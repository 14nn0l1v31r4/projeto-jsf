import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../context/AuthContext'
import { ApiError, authApi } from '../lib/api'
import { AuthPage } from './AuthPage'

function renderAuth(mode: 'login' | 'register', initialEntry = `/${mode}`) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/login" element={<AuthPage mode="login" />} />
          <Route path="/register" element={<AuthPage mode="register" />} />
          <Route path="/checkout" element={<div>Checkout Page</div>} />
          <Route path="/dashboard" element={<div>Dashboard Page</div>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('AuthPage', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('validates CPF and password byte length inline before calling register API', async () => {
    const user = userEvent.setup()
    const registerSpy = vi.spyOn(authApi, 'register')
    renderAuth('register')

    await user.type(screen.getByLabelText(/Nome completo/i), 'Ian Oliveira')
    await user.type(screen.getByLabelText(/E-mail/i), 'ian@boxclube.dev')
    await user.type(screen.getByLabelText(/CPF/i), '11111111111')
    await user.type(screen.getByLabelText(/Senha/i), '12345')
    await user.click(screen.getByRole('button', { name: /Criar conta/i }))

    expect(await screen.findByText(/CPF inválido/i)).toBeInTheDocument()
    expect(screen.getByText(/pelo menos 8 caracteres/i)).toBeInTheDocument()
    expect(registerSpy).not.toHaveBeenCalled()
  })

  it('logs in, persists session, and follows redirect query param', async () => {
    const user = userEvent.setup()
    vi.spyOn(authApi, 'login').mockResolvedValue({
      accessToken: 'jwt-live',
      expiresInSeconds: 3600,
      userId: 'u-1',
      name: 'Ian',
      email: 'ian@boxclube.dev',
    })

    renderAuth('login', '/login?redirect=%2Fcheckout')

    await user.type(screen.getByLabelText(/E-mail/i), 'ian@boxclube.dev')
    await user.type(screen.getByLabelText(/Senha/i), 'SenhaForte123')
    await user.click(screen.getByRole('button', { name: /Entrar na conta/i }))

    await waitFor(() => {
      expect(screen.getByText('Checkout Page')).toBeInTheDocument()
    })
  })

  it('displays ProblemDetail alert when API rejects credentials', async () => {
    const user = userEvent.setup()
    vi.spyOn(authApi, 'login').mockRejectedValue(
      new ApiError({ title: 'Unauthorized', status: 401, detail: 'E-mail ou senha invalidos.' }, 401),
    )

    renderAuth('login')
    await user.type(screen.getByLabelText(/E-mail/i), 'errado@boxclube.dev')
    await user.type(screen.getByLabelText(/Senha/i), 'SenhaErrada123')
    await user.click(screen.getByRole('button', { name: /Entrar na conta/i }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou senha invalidos.')
  })
})
