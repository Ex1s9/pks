import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { api, getStoredTokens, refreshSession, setTokens } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(Boolean(getStoredTokens().accessToken))

  useEffect(() => {
    const expired = () => setUser(null)
    const tokens = (event) => event.detail?.user && setUser(event.detail.user)
    window.addEventListener('auth:expired', expired)
    window.addEventListener('auth:tokens', tokens)
    if (getStoredTokens().accessToken) {
      api('/auth/me').then(setUser).catch(() => setTokens(null)).finally(() => setLoading(false))
    }
    return () => {
      window.removeEventListener('auth:expired', expired)
      window.removeEventListener('auth:tokens', tokens)
    }
  }, [])

  async function login(email, password) {
    const response = await api('/auth/login', { method: 'POST', body: { email, password } })
    setTokens(response)
    setUser(response.user)
  }

  async function logout() {
    const { refreshToken } = getStoredTokens()
    try {
      if (refreshToken) await api('/auth/logout', { method: 'POST', body: { refreshToken } })
    } finally {
      setTokens(null)
      setUser(null)
    }
  }

  async function changePassword(currentPassword, newPassword) {
    await api('/auth/password', { method: 'POST', body: { currentPassword, newPassword } })
    const tokens = await refreshSession()
    setUser(tokens.user)
  }

  const value = useMemo(() => ({
    user, loading, login, logout, changePassword,
    isAdmin: user?.roles?.includes('ADMINISTRATOR'),
    canEdit: user?.roles?.some((role) => role === 'OPERATOR' || role === 'ADMINISTRATOR'),
  }), [user, loading])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
