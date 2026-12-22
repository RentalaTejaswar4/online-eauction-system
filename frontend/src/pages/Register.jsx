import { useState } from 'react'
import { Link } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'
import PasswordInput from '../components/PasswordInput'
import SocialAuthButtons from '../components/SocialAuthButtons'

const initialForm = { username: '', email: '', password: '', firstName: '', lastName: '', accountType: 'BUYER' }

export default function Register() {
  const [form, setForm] = useState(initialForm)
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const { register } = useAuth()

  function update(field, value) { setForm({ ...form, [field]: value }) }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (form.password.length < 8 || form.password.length > 72) { setError('Password must contain between 8 and 72 characters.'); return }
    setSubmitting(true)
    try { await register({ ...form, email: form.email.trim() }); setSubmitted(true) }
    catch (requestError) { setError(errorMessage(requestError, 'We could not create your account.')) }
    finally { setSubmitting(false) }
  }

  return (
    <main className="auth-page auth-page-enhanced register-page">
      <section className="auth-intro auth-story">
        <p className="eyebrow">A PLACE FOR THE CURIOUS</p>
        <h1>Take your<br /><em>place.</em></h1>
        <p className="auth-story-copy">Join the house to follow lots, place bids, and find the piece that stays with you.</p>
        <div className="auth-story-notes" aria-label="Membership details">
          <p><span>01</span> Save the lots that catch your eye</p>
          <p><span>02</span> Bid as a buyer or list as a seller</p>
        </div>
        <span className="auth-story-mark" aria-hidden="true">E</span>
      </section>
      {submitted ? (
        <section className="auth-card registration-confirmation" role="status" aria-labelledby="registration-confirmation-title">
          <p className="eyebrow">REGISTRATION COMPLETE</p>
          <h2 id="registration-confirmation-title">Your account is registered.</h2>
          <p className="success-message">A verification link was sent to <strong>{form.email.trim()}</strong>.</p>
          <p>Verify your email before signing in. Check your spam folder if the message doesn’t arrive.</p>
          <Link className="button button-dark" to="/login">Go to sign in <span>→</span></Link>
        </section>
      ) : (
        <form className="auth-form auth-card" onSubmit={handleSubmit}>
          <div className="auth-card-heading">
            <p className="eyebrow">JOIN THE HOUSE</p>
            <h2>Create your account</h2>
            <p>It only takes a moment to get started.</p>
          </div>
          <SocialAuthButtons />
          <div className="form-row">
            <label htmlFor="register-first-name">First name<input id="register-first-name" autoComplete="given-name" required value={form.firstName} onChange={(event) => update('firstName', event.target.value)} /></label>
            <label htmlFor="register-last-name">Last name<input id="register-last-name" autoComplete="family-name" required value={form.lastName} onChange={(event) => update('lastName', event.target.value)} /></label>
          </div>
          <label htmlFor="register-username">Username<input id="register-username" autoComplete="username" required minLength="3" value={form.username} onChange={(event) => update('username', event.target.value)} /></label>
          <label htmlFor="register-email">Email<input id="register-email" autoComplete="email" required type="email" maxLength="120" value={form.email} onChange={(event) => update('email', event.target.value)} /></label>
          <PasswordInput id="register-password" label="Password" autoComplete="new-password" required minLength="8" maxLength="72" value={form.password} onChange={(event) => update('password', event.target.value)} />
          <label htmlFor="register-account-type">Account type<select id="register-account-type" value={form.accountType} onChange={(event) => update('accountType', event.target.value)}><option value="BUYER">Buyer</option><option value="SELLER">Seller</option></select></label>
          {error && <p className="error-message" role="alert">{error}</p>}
          <button className="button button-dark" type="submit" disabled={submitting}>
            {submitting ? 'Creating account…' : <>Create account <span>→</span></>}
          </button>
          <p className="form-foot">Already a member? <Link to="/login">Sign in</Link></p>
        </form>
      )}
    </main>
  )
}
