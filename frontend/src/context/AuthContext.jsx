import { useMemo, useState } from 'react'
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

  async function register(details) {
    const { data } = await api.post('/auth/register', details)
    localStorage.setItem('eauction_token', data.token)
    const nextUser = { id: data.userId, username: data.username, roles: data.roles }
    localStorage.setItem('eauction_user', JSON.stringify(nextUser)); setUser(nextUser)
    return nextUser
  }

  function logout() { localStorage.removeItem('eauction_token'); localStorage.removeItem('eauction_user'); setUser(null) }
  const value = useMemo(() => ({ user, login, register, logout }), [user])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
