import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { configureApiClient } from '../lib/api'
import type { AuthResponse } from '../types/api'

const STORAGE_KEY = 'boxclube.auth.v1'

export interface AuthUser {
  userId: string
  name: string
  email: string
}

interface StoredSession {
  accessToken: string
  expiresAtMs: number
  user: AuthUser
}

interface AuthContextValue {
  user: AuthUser | null
  token: string | null
  isAuthenticated: boolean
  setSession: (auth: AuthResponse) => void
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

function readInitialSession(): StoredSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as StoredSession
    if (!parsed.accessToken || !parsed.user || Date.now() >= parsed.expiresAtMs) {
      localStorage.removeItem(STORAGE_KEY)
      return null
    }
    return parsed
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSessionState] = useState<StoredSession | null>(() => readInitialSession())
  const tokenRef = useRef<string | null>(session?.accessToken ?? null)
  tokenRef.current = session?.accessToken ?? null

  const logout = useCallback(() => {
    tokenRef.current = null
    setSessionState(null)
    try {
      localStorage.removeItem(STORAGE_KEY)
    } catch {
      // ignore storage failure in private contexts
    }
  }, [])

  const setSession = useCallback((auth: AuthResponse) => {
    const next: StoredSession = {
      accessToken: auth.accessToken,
      expiresAtMs: Date.now() + auth.expiresInSeconds * 1000,
      user: {
        userId: auth.userId,
        name: auth.name,
        email: auth.email,
      },
    }
    tokenRef.current = next.accessToken
    setSessionState(next)
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
    } catch {
      // ignore storage failure
    }
  }, [])

  configureApiClient({
    getToken: () => tokenRef.current,
    onUnauthorized: logout,
  })

  const value = useMemo<AuthContextValue>(
    () => ({
      user: session?.user ?? null,
      token: session?.accessToken ?? null,
      isAuthenticated: Boolean(session?.accessToken),
      setSession,
      logout,
    }),
    [session, setSession, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return ctx
}
