import { useEffect, useState } from 'react'
import useAuth from '../hooks/useAuth'
import api from '../services/api'
import { errorMessage } from '../utils/errorMessage'
import './AccountPages.css'

export default function Profile() {
  const { logout } = useAuth()
  const [profile, setProfile] = useState(null)
  const [form, setForm] = useState({ email: '', firstName: '', lastName: '' })
  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' })
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  useEffect(() => { api.get('/users/profile').then(({ data }) => { setProfile(data); setForm({ email: data.email, firstName: data.firstName, lastName: data.lastName }) }).catch((requestError) => setError(errorMessage(requestError, 'Profile could not be loaded.'))) }, [])
  async function updateProfile(event) { event.preventDefault(); setMessage(''); setError(''); try { const { data } = await api.put('/users/profile', form); setProfile(data); setMessage('Profile updated.') } catch (requestError) { setError(errorMessage(requestError, 'Profile could not be updated.')) } }
  async function changePassword(event) { event.preventDefault(); setMessage(''); setError(''); try { await api.put('/users/change-password', passwords); setPasswords({ currentPassword: '', newPassword: '' }); setMessage('Password changed.'); } catch (requestError) { setError(errorMessage(requestError, 'Password could not be changed.')) } }
  if (!profile) return <main className="state-message account-page">{error || 'Loading profile...'}</main>
  return <main className="account-page"><p className="eyebrow">ACCOUNT / {profile.roles.join(' / ')}</p><h1>Your <em>profile.</em></h1><div className="account-grid"><form className="account-form" onSubmit={updateProfile}><h2>Personal details</h2><label>First name<input required value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} /></label><label>Last name<input required value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} /></label><label>Email<input required type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /></label><button className="button button-dark" type="submit">Save details <span>→</span></button></form><form className="account-form" onSubmit={changePassword}><h2>Security</h2><label>Current password<input required type="password" value={passwords.currentPassword} onChange={(event) => setPasswords({ ...passwords, currentPassword: event.target.value })} /></label><label>New password<input required minLength="8" type="password" value={passwords.newPassword} onChange={(event) => setPasswords({ ...passwords, newPassword: event.target.value })} /></label><button className="button button-small" type="submit">Change password</button></form></div>{message && <p className="success-message">{message}</p>}{error && <p className="error-message">{error}</p>}<button className="text-link account-logout" onClick={logout}>Sign out <span>→</span></button></main>
}
