import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'
import PasswordInput from '../components/PasswordInput'
import SocialAuthButtons from '../components/SocialAuthButtons'

export default function Login() {
  const location = useLocation()
  const [credentials, setCredentials] = useState({ username: '', password: '' })
  const [error, setError] = useState(
    new URLSearchParams(location.search).has('oauthError')
      ? 'Social sign-in could not be completed. Check your provider account and try again.'
      : '',
  )
  const [submitting, setSubmitting] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try { await login(credentials); navigate(location.state?.from?.pathname || '/dashboard') }
    catch (requestError) { setError(errorMessage(requestError, 'Those credentials did not match an account.')) }
    finally { setSubmitting(false) }
  }

  return (
    <main className="auth-page auth-page-enhanced">
      <section className="auth-intro auth-story">
        <p className="eyebrow">WELCOME BACK</p>
        <h1>The floor is<br /><em>open.</em></h1>
        <p className="auth-story-copy">Sign in to follow your bids, discover new lots, and make your next move.</p>
        <div className="auth-story-notes" aria-label="Your auction house">
          <p><span>01</span> Keep an eye on the lots you love</p>
          <p><span>02</span> Pick up where your bidding left off</p>
        </div>
        <span className="auth-story-mark" aria-hidden="true">E</span>
      </section>
      <form className="auth-form auth-card" onSubmit={handleSubmit}>
        <div className="auth-card-heading">
          <p className="eyebrow">MEMBER ACCESS</p>
          <h2>Sign in to your account</h2>
          <p>Enter your details to get back to the auction floor.</p>
        </div>
        <label htmlFor="login-username">Username<input id="login-username" autoComplete="username" required value={credentials.username} onChange={(event) => setCredentials({ ...credentials, username: event.target.value })} /></label>
        <PasswordInput id="login-password" label="Password" autoComplete="current-password" required value={credentials.password} onChange={(event) => setCredentials({ ...credentials, password: event.target.value })} />
        {error && <p className="error-message" role="alert">{error}</p>}
        <button className="button button-dark" type="submit" disabled={submitting}>
          {submitting ? 'Signing in…' : <>Sign in <span>→</span></>}
        </button>
        <SocialAuthButtons />
        <div className="auth-card-links">
          <p className="form-foot"><Link to="/forgot-password">Forgot your password?</Link></p>
          <p className="form-foot">New to the house? <Link to="/register">Create an account</Link></p>
          <p className="form-foot"><Link to="/admin-login">Administrator sign in</Link></p>
        </div>
      </form>
    </main>
  )
}
