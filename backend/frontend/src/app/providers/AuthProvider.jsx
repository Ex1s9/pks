import { useEffect, useMemo, useState } from 'react'
import { AuthContext, sessionApi } from '../../entities/session'
import { getStoredTokens, refreshSession, setTokens } from '../../shared/api'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(() => {
    const tokens = getStoredTokens()
    return Boolean(tokens.accessToken || tokens.refreshToken)
  })

  useEffect(() => {
    let active = true
    const expired = () => setUser(null)
    const updated = event => {
      if (event.detail?.user) setUser(event.detail.user)
    }
    window.addEventListener('auth:expired', expired)
    window.addEventListener('auth:tokens', updated)
    const tokens = getStoredTokens()
    if (tokens.accessToken || tokens.refreshToken) {
      const restore = tokens.accessToken ? sessionApi.me() : refreshSession().then(result => result.user)
      restore.then(result => {
        if (active) setUser(result)
      }).catch(() => {
        if (active) setTokens(null)
      }).finally(() => {
        if (active) setLoading(false)
      })
    }
    return () => {
      active = false
      window.removeEventListener('auth:expired', expired)
      window.removeEventListener('auth:tokens', updated)
    }
  }, [])

  async function login(email, password) {
    const result = await sessionApi.login(email, password)
    setTokens(result)
    setUser(result.user)
  }

  async function logout() {
    const { refreshToken } = getStoredTokens()
    try {
      if (refreshToken) await sessionApi.logout(refreshToken)
    } catch {
      // Local logout must also work when the server is unavailable.
    } finally {
      setTokens(null)
      setUser(null)
    }
  }

  async function changePassword(currentPassword, newPassword) {
    await sessionApi.changePassword(currentPassword, newPassword)
    const result = await refreshSession()
    setUser(result.user)
  }

  const value = useMemo(() => ({
    user, loading, login, logout, changePassword,
    isAdmin: Boolean(user?.roles?.includes('ADMINISTRATOR')),
    canEdit: Boolean(user?.roles?.some(role => role === 'OPERATOR' || role === 'ADMINISTRATOR')),
  }), [user, loading])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
