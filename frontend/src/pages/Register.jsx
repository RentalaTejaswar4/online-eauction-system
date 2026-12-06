import { useState } from 'react'
import { Link } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'
import PasswordInput from '../components/PasswordInput'

const initialForm = { username: '', email: '', password: '', firstName: '', lastName: '', accountType: 'BUYER' }

export default function Register() {
  const [form, setForm] = useState(initialForm)
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const { register } = useAuth()

  function update(field, value) { setForm({ ...form, [field]: value }) }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (form.password.length < 8 || form.password.length > 72) { setError('Password must contain between 8 and 72 characters.'); return }
    try { await register({ ...form, email: form.email.trim() }); setSubmitted(true) }
    catch (requestError) { setError(errorMessage(requestError, 'We could not create your account.')) }
  }

  return <main className="auth-page register-page"><div className="auth-intro"><p className="eyebrow">A PLACE FOR THE CURIOUS</p><h1>Take your<br /><em>place.</em></h1><p>Join the house to follow lots, place bids, and find the piece that stays with you.</p></div>{submitted ? <div className="auth-form"><p className="success-message" role="status">We sent a verification link to <strong>{form.email.trim()}</strong>. Open it to verify your email before signing in. Check your spam folder if it doesn’t arrive.</p><p className="form-foot"><Link to="/login">Go to sign in</Link></p></div> : <form className="auth-form" onSubmit={handleSubmit}><div className="form-row"><label htmlFor="register-first-name">First name<input id="register-first-name" autoComplete="given-name" required value={form.firstName} onChange={(event) => update('firstName', event.target.value)} /></label><label htmlFor="register-last-name">Last name<input id="register-last-name" autoComplete="family-name" required value={form.lastName} onChange={(event) => update('lastName', event.target.value)} /></label></div><label htmlFor="register-username">Username<input id="register-username" autoComplete="username" required minLength="3" value={form.username} onChange={(event) => update('username', event.target.value)} /></label><label htmlFor="register-email">Email<input id="register-email" autoComplete="email" required type="email" maxLength="120" value={form.email} onChange={(event) => update('email', event.target.value)} /></label><PasswordInput id="register-password" label="Password" autoComplete="new-password" required minLength="8" maxLength="72" value={form.password} onChange={(event) => update('password', event.target.value)} /><label htmlFor="register-account-type">Account type<select id="register-account-type" value={form.accountType} onChange={(event) => update('accountType', event.target.value)}><option value="BUYER">Buyer</option><option value="SELLER">Seller</option></select></label>{error && <p className="error-message" role="alert">{error}</p>}<button className="button button-dark" type="submit">Create account <span>→</span></button><p className="form-foot">Already a member? <Link to="/login">Sign in</Link></p></form>}</main>
}
