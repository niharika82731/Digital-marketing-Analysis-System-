
import { useState } from 'react'
import { useAuth } from '../AuthContext'
import api, { errorInfo } from '../api'

export default function Settings() {
  const { user, updateUser } = useAuth()

  const [fullName, setFullName] = useState(user?.fullName || '')
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')

  const [profileMessage, setProfileMessage] = useState('')
  const [passwordMessage, setPasswordMessage] = useState('')
  const [profileError, setProfileError] = useState('')
  const [passwordError, setPasswordError] = useState('')

  const [savingProfile, setSavingProfile] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)

  const joined = user?.createdAt
    ? new Date(user.createdAt).toLocaleDateString('en-IN', { dateStyle: 'long' })
    : '-'

  const saveProfile = async (e) => {
    e.preventDefault()
    setProfileMessage('')
    setProfileError('')

    if (fullName.trim().length < 2) {
      setProfileError('Name must contain at least 2 characters.')
      return
    }

    setSavingProfile(true)
    try {
      const { data } = await api.put('/auth/profile', {
        fullName: fullName.trim()
      })
      updateUser(data)
      setFullName(data.fullName)
      setProfileMessage('Profile updated successfully.')
    } catch (err) {
      setProfileError(errorInfo(err).message)
    } finally {
      setSavingProfile(false)
    }
  }

  const changePassword = async (e) => {
    e.preventDefault()
    setPasswordMessage('')
    setPasswordError('')

    if (newPassword.length < 8) {
      setPasswordError('New password must be at least 8 characters.')
      return
    }

    if (newPassword !== confirmPassword) {
      setPasswordError('New password and confirmation do not match.')
      return
    }

    setSavingPassword(true)
    try {
      const { data } = await api.put('/auth/password', {
        currentPassword,
        newPassword
      })
      setPasswordMessage(data.message || 'Password changed successfully.')
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      setPasswordError(errorInfo(err).message)
    } finally {
      setSavingPassword(false)
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Settings</h1>
          <p className="muted">Manage your account and security.</p>
        </div>
      </div>

      <div className="card settings">
        <h2>Account information</h2>
        <dl>
          <dt>Email</dt>
          <dd>{user?.email}</dd>
          <dt>Member since</dt>
          <dd>{joined}</dd>
        </dl>
      </div>

      <div className="card settings">
        <h2>Edit profile</h2>
        <p className="muted">Update the name associated with your account.</p>

        <form onSubmit={saveProfile}>
          <label className="field">
            <span>Full name</span>
            <input
              type="text"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              minLength={2}
              maxLength={100}
              required
            />
          </label>

          {profileError && <p className="err">{profileError}</p>}
          {profileMessage && <p className="success">{profileMessage}</p>}

          <button type="submit" disabled={savingProfile}>
            {savingProfile ? 'Saving...' : 'Save changes'}
          </button>
        </form>
      </div>

      <div className="card settings">
        <h2>Change password</h2>
        <p className="muted">Choose a new password with at least 8 characters.</p>

        <form onSubmit={changePassword}>
          <label className="field">
            <span>Current password</span>
            <input
              type="password"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </label>

          <label className="field">
            <span>New password</span>
            <input
              type="password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              minLength={8}
              maxLength={64}
              autoComplete="new-password"
              required
            />
          </label>

          <label className="field">
            <span>Confirm new password</span>
            <input
              type="password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              minLength={8}
              maxLength={64}
              autoComplete="new-password"
              required
            />
          </label>

          {passwordError && <p className="err">{passwordError}</p>}
          {passwordMessage && <p className="success">{passwordMessage}</p>}

          <button type="submit" disabled={savingPassword}>
            {savingPassword ? 'Updating...' : 'Update password'}
          </button>
        </form>
      </div>
    </>
  )
}
