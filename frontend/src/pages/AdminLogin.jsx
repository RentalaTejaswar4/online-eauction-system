import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'

export default function AdminLogin() {
  const [credentials, setCredentials] = useState({ username: '', password: '' })
  const [error, setError] = useState('')
  const { login, logout } = useAuth()
  const navigate = useNavigate()

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    try {
      const user = await login(credentials)
      if (!user.roles?.includes('ADMIN')) {
        logout()
        setError('This account is not authorized for administrator access.')
        return
      }
      navigate('/dashboard')
    } catch (requestError) {
      setError(errorMessage(requestError, 'Those credentials did not match an administrator account.'))
    }
  }

  return <main className="auth-page"><div className="auth-intro"><p className="eyebrow">ADMINISTRATION</p><h1>Control<br /><em>room.</em></h1><p>Sign in with your administrator account to manage the auction house.</p></div><form className="auth-form" onSubmit={handleSubmit}><label>Username<input required value={credentials.username} onChange={(event) => setCredentials({ ...credentials, username: event.target.value })} /></label><label>Password<input required type="password" value={credentials.password} onChange={(event) => setCredentials({ ...credentials, password: event.target.value })} /></label>{error && <p className="error-message">{error}</p>}<button className="button button-dark" type="submit">Admin sign in <span>→</span></button><p className="form-foot"><Link to="/login">Buyer or seller sign in</Link></p></form></main>
}
