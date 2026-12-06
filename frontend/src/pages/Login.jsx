import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'
import PasswordInput from '../components/PasswordInput'

export default function Login() {
  const [credentials, setCredentials] = useState({ username: '', password: '' })
  const [error, setError] = useState('')
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    try { await login(credentials); navigate(location.state?.from?.pathname || '/dashboard') }
    catch (error) { setError(errorMessage(error, 'Those credentials did not match an account.')) }
  }

  return <main className="auth-page"><div className="auth-intro"><p className="eyebrow">WELCOME BACK</p><h1>The floor is<br /><em>open.</em></h1><p>Sign in to follow your bids and make your next move.</p></div><form className="auth-form" onSubmit={handleSubmit}><label htmlFor="login-username">Username<input id="login-username" autoComplete="username" required value={credentials.username} onChange={(event) => setCredentials({ ...credentials, username: event.target.value })} /></label><PasswordInput id="login-password" label="Password" autoComplete="current-password" required value={credentials.password} onChange={(event) => setCredentials({ ...credentials, password: event.target.value })} />{error && <p className="error-message" role="alert">{error}</p>}<button className="button button-dark" type="submit">Sign in <span>→</span></button><p className="form-foot"><Link to="/forgot-password">Forgot your password?</Link></p><p className="form-foot">New to the house? <Link to="/register">Create an account</Link></p><p className="form-foot"><Link to="/admin-login">Administrator sign in</Link></p></form></main>
}
