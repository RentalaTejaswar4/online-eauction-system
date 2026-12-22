import { useCallback, useMemo, useState } from 'react'
import AuthContext from './AuthContext.js'
import api from '../services/api'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('eauction_user')) || null } catch { return null }
  })

  async function login(credentials) {
    const { data } = await api.post('/auth/login', credentials)
    localStorage.setItem('eauction_token', data.token)
    const nextUser = { id: data.userId, username: data.username, roles: data.roles }
    localStorage.setItem('eauction_user', JSON.stringify(nextUser)); setUser(nextUser)
    return nextUser
  }

  const loginWithToken = useCallback((token) => {
    const tokenPayload = token.split('.')[1]
    if (!tokenPayload) throw new Error('The social sign-in response was invalid.')

    const base64 = tokenPayload.replace(/-/g, '+').replace(/_/g, '/')
    const paddedBase64 = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')
    const bytes = Uint8Array.from(atob(paddedBase64), (character) => character.charCodeAt(0))
    const payload = JSON.parse(new TextDecoder().decode(bytes))
    if (!payload.userId || !payload.sub || !Array.isArray(payload.roles)) {
      throw new Error('The social sign-in response was incomplete.')
    }

    const nextUser = { id: payload.userId, username: payload.sub, roles: payload.roles }
    localStorage.setItem('eauction_token', token)
    localStorage.setItem('eauction_user', JSON.stringify(nextUser))
    setUser(nextUser)
    return nextUser
  }, [])

  async function register(details) {
    const { data } = await api.post('/auth/register', details)
    return data
  }

  function logout() { localStorage.removeItem('eauction_token'); localStorage.removeItem('eauction_user'); setUser(null) }
  const value = useMemo(() => ({ user, login, loginWithToken, register, logout }), [user, loginWithToken])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
