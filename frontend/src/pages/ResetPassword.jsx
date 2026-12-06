import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import PasswordInput from '../components/PasswordInput'
import api from '../services/api'
import { errorMessage } from '../utils/errorMessage'

export default function ResetPassword() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') || ''
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [completed, setCompleted] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (password.length < 8 || password.length > 72) {
      setError('Password must contain between 8 and 72 characters.')
      return
    }

    setSubmitting(true)
    try {
      await api.post('/auth/reset-password', { token, password })
      setCompleted(true)
    } catch (requestError) {
      setError(errorMessage(requestError, 'This reset link is invalid or has expired.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-intro">
        <p className="eyebrow">ACCOUNT RECOVERY</p>
        <h1>Choose a<br /><em>new key.</em></h1>
        <p>Set a new password for your eAuction account.</p>
      </div>
      <form className="auth-form" onSubmit={handleSubmit}>
        {!token && <p className="error-message" role="alert">This reset link is invalid or incomplete.</p>}
        {token && !completed && <PasswordInput id="reset-password" label="New password" autoComplete="new-password" required minLength="8" maxLength="72" value={password} onChange={(event) => setPassword(event.target.value)} />}
        {error && <p className="error-message" role="alert">{error}</p>}
        {completed
          ? <p className="success-message" role="status">Your password has been updated. <Link to="/login">Sign in</Link></p>
          : token && <button className="button button-dark" type="submit" disabled={submitting}>{submitting ? 'Updating…' : 'Update password'} <span>→</span></button>}
        {!completed && <p className="form-foot"><Link to="/login">Back to sign in</Link></p>}
      </form>
    </main>
  )
}
