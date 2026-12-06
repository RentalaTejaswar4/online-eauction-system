import { useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../services/api'
import { errorMessage } from '../utils/errorMessage'

export default function ForgotPassword() {
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await api.post('/auth/forgot-password', { email: email.trim() })
      setSubmitted(true)
    } catch (requestError) {
      setError(errorMessage(requestError, 'We could not send a reset link. Please try again.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-intro">
        <p className="eyebrow">ACCOUNT RECOVERY</p>
        <h1>Find your<br /><em>way back.</em></h1>
        <p>We’ll email a secure reset link to the address on your account. Gmail, Outlook, and organization email addresses are supported.</p>
      </div>
      <form className="auth-form" onSubmit={handleSubmit}>
        <label htmlFor="recovery-email">Email
          <input id="recovery-email" type="email" autoComplete="email" maxLength="120" required value={email} onChange={(event) => setEmail(event.target.value)} />
        </label>
        {error && <p className="error-message" role="alert">{error}</p>}
        {submitted && <p className="success-message" role="status">If an account exists for that email, a reset link has been sent.</p>}
        <button className="button button-dark" type="submit" disabled={submitting}>{submitting ? 'Sending…' : 'Send reset link'} <span>→</span></button>
        <p className="form-foot"><Link to="/login">Back to sign in</Link></p>
      </form>
    </main>
  )
}
