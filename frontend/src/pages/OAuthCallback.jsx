import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'

export default function OAuthCallback() {
  const [token] = useState(() => new URLSearchParams(window.location.hash.slice(1)).get('token'))
  const { loginWithToken } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    window.history.replaceState(null, '', `${window.location.pathname}${window.location.search}`)
    if (!token) return

    try {
      loginWithToken(token)
      navigate('/dashboard', { replace: true })
    } catch {
      navigate('/login?oauthError=1', { replace: true })
    }
  }, [loginWithToken, navigate, token])

  return (
    <main className="placeholder-page oauth-callback" aria-live="polite">
      {!token
        ? <>
            <p className="eyebrow">SIGN-IN ISSUE</p>
            <h1>We could not<br /><em>finish signing in.</em></h1>
            <p className="error-message">The social sign-in response did not include an authentication token.</p>
            <Link className="button button-dark" to="/login">Back to sign in <span>→</span></Link>
          </>
        : <p>Signing you in…</p>}
    </main>
  )
}
