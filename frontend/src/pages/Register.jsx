import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'

const initialForm = { username: '', email: '', password: '', firstName: '', lastName: '', accountType: 'BUYER' }

export default function Register() {
  const [form, setForm] = useState(initialForm)
  const [error, setError] = useState('')
  const { register } = useAuth()
  const navigate = useNavigate()

  function update(field, value) { setForm({ ...form, [field]: value }) }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (form.password.length < 8) { setError('Password must contain at least 8 characters.'); return }
    try { await register(form); navigate('/dashboard') }
    catch (requestError) { setError(errorMessage(requestError, 'We could not create your account.')) }
  }

  return <main className="auth-page register-page"><div className="auth-intro"><p className="eyebrow">A PLACE FOR THE CURIOUS</p><h1>Take your<br /><em>place.</em></h1><p>Join the house to follow lots, place bids, and find the piece that stays with you.</p></div><form className="auth-form" onSubmit={handleSubmit}><div className="form-row"><label>First name<input required value={form.firstName} onChange={(event) => update('firstName', event.target.value)} /></label><label>Last name<input required value={form.lastName} onChange={(event) => update('lastName', event.target.value)} /></label></div><label>Username<input required minLength="3" value={form.username} onChange={(event) => update('username', event.target.value)} /></label><label>Email<input required type="email" value={form.email} onChange={(event) => update('email', event.target.value)} /></label><label>Password<input required minLength="8" type="password" value={form.password} onChange={(event) => update('password', event.target.value)} /></label><label>Account type<select value={form.accountType} onChange={(event) => update('accountType', event.target.value)}><option value="BUYER">Buyer</option><option value="SELLER">Seller</option></select></label>{error && <p className="error-message">{error}</p>}<button className="button button-dark" type="submit">Create account <span>→</span></button><p className="form-foot">Already a member? <Link to="/login">Sign in</Link></p></form></main>
}
