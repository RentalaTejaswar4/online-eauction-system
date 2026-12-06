import { useMemo, useState } from 'react'
import { dashboardService } from '../services/dashboardService'

const ROLES = ['ADMIN', 'SELLER', 'BUYER']

function errorText(error, fallback) {
  return error.response?.data?.message || fallback
}

export default function AdminUserManagement({ users, currentAdminId, onUserUpdated, onUserDeleted }) {
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [editingId, setEditingId] = useState(null)
  const [draft, setDraft] = useState(null)
  const [busyId, setBusyId] = useState(null)
  const [feedback, setFeedback] = useState(null)

  const visibleUsers = useMemo(() => {
    const query = search.trim().toLowerCase()
    return users.filter((user) => {
      const searchable = [user.username, user.email, user.firstName, user.lastName].join(' ').toLowerCase()
      const matchesSearch = !query || searchable.includes(query)
      const matchesRole = roleFilter === 'ALL' || user.roles.includes(roleFilter)
      const matchesStatus = statusFilter === 'ALL'
        || (statusFilter === 'ACTIVE' && user.active)
        || (statusFilter === 'INACTIVE' && !user.active)
        || (statusFilter === 'UNVERIFIED' && !user.emailVerified)
      return matchesSearch && matchesRole && matchesStatus
    })
  }, [users, search, roleFilter, statusFilter])

  const beginEdit = (user) => {
    setEditingId(user.id)
    setDraft({
      email: user.email,
      firstName: user.firstName,
      lastName: user.lastName,
      roles: [...user.roles],
    })
    setFeedback(null)
  }

  const updateDraft = (field, value) => setDraft((current) => ({ ...current, [field]: value }))

  const toggleRole = (role) => {
    setDraft((current) => ({
      ...current,
      roles: current.roles.includes(role)
        ? current.roles.filter((item) => item !== role)
        : [...current.roles, role],
    }))
  }

  const saveUser = async (user) => {
    setBusyId(user.id)
    setFeedback(null)
    try {
      const { data } = await dashboardService.updateUser(user.id, draft)
      onUserUpdated(data)
      setEditingId(null)
      setDraft(null)
      setFeedback({
        type: 'success',
        text: data.email.toLowerCase() !== user.email.toLowerCase()
          ? 'Profile updated. The account must verify its new email before signing in.'
          : 'Profile updated.',
      })
    } catch (error) {
      setFeedback({ type: 'error', text: errorText(error, 'The profile could not be updated.') })
    } finally {
      setBusyId(null)
    }
  }

  const toggleStatus = async (user) => {
    setBusyId(user.id)
    setFeedback(null)
    try {
      const { data } = await dashboardService.setUserStatus(user.id, !user.active)
      onUserUpdated(data)
      setFeedback({ type: 'success', text: `${user.username}'s account is now ${data.active ? 'active' : 'inactive'}.` })
    } catch (error) {
      setFeedback({ type: 'error', text: errorText(error, 'The account status could not be changed.') })
    } finally {
      setBusyId(null)
    }
  }

  const sendPasswordReset = async (user) => {
    setBusyId(user.id)
    setFeedback(null)
    try {
      await dashboardService.sendPasswordReset(user.id)
      setFeedback({ type: 'success', text: `Password-reset link sent to ${user.email}.` })
    } catch (error) {
      setFeedback({ type: 'error', text: errorText(error, 'The password-reset link could not be sent.') })
    } finally {
      setBusyId(null)
    }
  }

  const deleteUser = async (user) => {
    if (!window.confirm(`Permanently delete ${user.username}? Accounts with auction or bid history can only be deactivated.`)) return
    setBusyId(user.id)
    setFeedback(null)
    try {
      await dashboardService.deleteUser(user.id)
      onUserDeleted(user.id)
      setFeedback({ type: 'success', text: `${user.username}'s account was deleted.` })
    } catch (error) {
      setFeedback({ type: 'error', text: errorText(error, 'The account could not be deleted.') })
    } finally {
      setBusyId(null)
    }
  }

  return (
    <section className="dashboard-list admin-user-management" aria-labelledby="admin-users-title">
      <div className="dashboard-list-heading">
        <div><p className="eyebrow">ACCESS CONTROL</p><h2 id="admin-users-title">Manage user profiles</h2></div>
        <span className="admin-user-count">{users.length} accounts</span>
      </div>
      <p className="admin-user-help">Update account details and access, send password-reset links, or deactivate accounts with auction history. Changing an email sends a verification link and pauses sign-in until verified.</p>
      {feedback && <p className={`admin-user-feedback ${feedback.type}`} role="status">{feedback.text}</p>}
      <div className="admin-user-filters">
        <label>
          Search
          <input type="search" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Name, username, or email" />
        </label>
        <label>
          Role
          <select value={roleFilter} onChange={(event) => setRoleFilter(event.target.value)}>
            <option value="ALL">All roles</option>
            {ROLES.map((role) => <option key={role} value={role}>{role}</option>)}
          </select>
        </label>
        <label>
          Account status
          <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="ALL">All accounts</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="UNVERIFIED">Email unverified</option>
          </select>
        </label>
      </div>
      {visibleUsers.length === 0
        ? <p className="state-message">No users match these filters.</p>
        : <div className="admin-user-grid">
          {visibleUsers.map((user) => {
            const isEditing = editingId === user.id
            const isSelf = user.id === currentAdminId
            const busy = busyId === user.id
            return (
              <article className="admin-user-card" key={user.id}>
                <div className="admin-user-summary">
                  <div>
                    <h3>{[user.firstName, user.lastName].filter(Boolean).join(' ') || user.username}</h3>
                    <p className="admin-user-username">@{user.username}</p>
                    <p className="admin-user-email">{user.email}</p>
                  </div>
                  <div className="admin-user-badges">
                    <span className={user.active ? 'user-badge active' : 'user-badge inactive'}>{user.active ? 'Active' : 'Inactive'}</span>
                    <span className={user.emailVerified ? 'user-badge verified' : 'user-badge unverified'}>
                      {user.emailVerified ? 'Email verified' : 'Email unverified'}
                    </span>
                  </div>
                </div>
                {!isEditing
                  ? <>
                    <div className="admin-user-roles">{user.roles.map((role) => <span key={role}>{role}</span>)}</div>
                    <p className="admin-user-created">Joined {new Date(user.createdAt).toLocaleDateString()}</p>
                    <div className="admin-user-actions">
                      <button className="button button-small" type="button" disabled={busy} onClick={() => beginEdit(user)}>Edit profile</button>
                      <button className="button button-small" type="button" disabled={busy || isSelf} onClick={() => toggleStatus(user)}>
                        {user.active ? 'Deactivate' : 'Activate'}
                      </button>
                      <button className="button button-small" type="button" disabled={busy} onClick={() => sendPasswordReset(user)}>Send reset link</button>
                      <button className="button button-danger-outline" type="button" disabled={busy || isSelf} onClick={() => deleteUser(user)}>Delete</button>
                    </div>
                  </>
                  : <form className="admin-user-edit" onSubmit={(event) => { event.preventDefault(); saveUser(user) }}>
                    <label>First name<input required maxLength="80" value={draft.firstName} onChange={(event) => updateDraft('firstName', event.target.value)} /></label>
                    <label>Last name<input required maxLength="80" value={draft.lastName} onChange={(event) => updateDraft('lastName', event.target.value)} /></label>
                    <label className="admin-user-email-field">Email<input required type="email" maxLength="120" value={draft.email} onChange={(event) => updateDraft('email', event.target.value)} /></label>
                    <fieldset>
                      <legend>Roles</legend>
                      {ROLES.map((role) => (
                        <label key={role}>
                          <input type="checkbox" checked={draft.roles.includes(role)} onChange={() => toggleRole(role)} />
                          {role}
                        </label>
                      ))}
                    </fieldset>
                    <div className="admin-user-actions">
                      <button className="button button-dark" type="submit" disabled={busy || draft.roles.length === 0}>Save changes</button>
                      <button className="button button-small" type="button" disabled={busy} onClick={() => { setEditingId(null); setDraft(null) }}>Cancel</button>
                    </div>
                  </form>}
              </article>
            )
          })}
        </div>}
    </section>
  )
}
