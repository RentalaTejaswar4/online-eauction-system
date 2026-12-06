import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import api from '../services/api'
import { errorMessage } from '../utils/errorMessage'

export default function VerifyEmail() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') || ''
  const [error, setError] = useState('')
  const [verified, setVerified] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await api.post('/auth/verify-email', { token })
      setVerified(true)
    } catch (requestError) {
      setError(errorMessage(requestError, 'This verification link is invalid or has expired.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-intro">
        <p className="eyebrow">EMAIL VERIFICATION</p>
        <h1>Confirm your<br /><em>address.</em></h1>
        <p>Verify your email address to activate your eAuction account.</p>
      </div>
      <form className="auth-form" onSubmit={handleSubmit}>
        {!token && <p className="error-message" role="alert">This verification link is invalid or incomplete.</p>}
        {error && <p className="error-message" role="alert">{error}</p>}
        {verified
          ? <p className="success-message" role="status">Your email is verified. <Link to="/login">Sign in</Link></p>
          : token && <button className="button button-dark" type="submit" disabled={submitting}>{submitting ? 'Verifying…' : 'Verify email'} <span>→</span></button>}
        {!verified && <p className="form-foot"><Link to="/login">Back to sign in</Link></p>}
      </form>
    </main>
  )
}
