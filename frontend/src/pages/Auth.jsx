
import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext'
import { errorInfo } from '../api'

// Keep Field outside Auth so React does not recreate it on every keystroke.
function Field({ k, label, type = 'text', ph, form, setForm, err, isReg }) {
  return (
    <label className="field">
      <span>{label}</span>
      <input
        type={type}
        value={form[k]}
        onChange={(e) =>
          setForm((prev) => ({ ...prev, [k]: e.target.value }))
        }
        placeholder={ph}
        className={err.fields[k] ? 'bad' : ''}
        autoComplete={
          k === 'password'
            ? (isReg ? 'new-password' : 'current-password')
            : k === 'fullName'
              ? 'name'
              : 'email'
        }
      />
      {err.fields[k] && <small className="err">{err.fields[k]}</small>}
    </label>
  )
}

export default function Auth({ mode }) {
  const isReg = mode === 'register'
  const { user, login, register } = useAuth()
  const nav = useNavigate()

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: ''
  })

  const [err, setErr] = useState({ message: '', fields: {} })
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to="/dashboard" replace />

  const submit = async (e) => {
    e.preventDefault()

    const fields = {}

    if (isReg && form.fullName.trim().length < 2) {
      fields.fullName = 'Enter your full name'
    }

    if (!/^\S+@\S+\.\S+$/.test(form.email)) {
      fields.email = 'Enter a valid email'
    }

    if (form.password.length < (isReg ? 8 : 1)) {
      fields.password = isReg
        ? 'Use at least 8 characters'
        : 'Enter your password'
    }

    if (Object.keys(fields).length) {
      return setErr({ message: '', fields })
    }

    setBusy(true)
    setErr({ message: '', fields: {} })

    try {
      await (
        isReg
          ? register(form)
          : login({ email: form.email, password: form.password })
      )
      nav('/dashboard')
    } catch (ex) {
      setErr(errorInfo(ex))
    } finally {
      setBusy(false)
    }
  }

  const fieldProps = { form, setForm, err, isReg }

  return (
    <div className="auth-page">
      <div className="auth-side">
        <div className="brand">
          <span className="logo">D</span> Digital Marketing Analysis
        </div>
        <h2>From first draft to measured results.</h2>
        <p>Your campaigns, creatives and predictions stay private to your account.</p>
      </div>

      <form className="auth-card" onSubmit={submit} noValidate>
        <h1>{isReg ? 'Create your account' : 'Welcome back'}</h1>
        <p className="muted">
          {isReg ? 'It takes less than a minute.' : 'Log in to open your dashboard.'}
        </p>

        {err.message && <div className="alert">{err.message}</div>}

        {isReg && (
          <Field
            {...fieldProps}
            k="fullName"
            label="Full name"
            ph="Asha Rao"
          />
        )}

        <Field
          {...fieldProps}
          k="email"
          label="Email"
          type="email"
          ph="you@example.com"
        />

        <Field
          {...fieldProps}
          k="password"
          label="Password"
          type="password"
          ph={isReg ? 'At least 8 characters' : 'Your password'}
        />

        <button className="btn full" disabled={busy}>
          {busy ? 'Please wait...' : isReg ? 'Create account' : 'Log in'}
        </button>

        <p className="muted center">
          {isReg ? 'Already registered?' : 'New here?'}{' '}
          <Link to={isReg ? '/login' : '/register'}>
            {isReg ? 'Log in' : 'Create an account'}
          </Link>
        </p>
      </form>
    </div>
  )
}
