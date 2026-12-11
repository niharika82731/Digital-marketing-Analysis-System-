import { createContext, useContext, useState, useCallback } from 'react'
import { CheckCircle2, XCircle } from 'lucide-react'

const ToastCtx = createContext(() => {})
export const useToast = () => useContext(ToastCtx)

/** Small pop-up messages (success / error). */
export function ToastProvider({ children }) {
  const [items, setItems] = useState([])
  const notify = useCallback((message, type = 'ok') => {
    const id = Math.random()
    setItems((s) => [...s, { id, message, type }])
    setTimeout(() => setItems((s) => s.filter((x) => x.id !== id)), 4000)
  }, [])
  return (
    <ToastCtx.Provider value={notify}>
      {children}
      <div className="toasts">{items.map((t) => (
        <div key={t.id} className={`toast ${t.type}`}>{t.type === 'ok' ? <CheckCircle2 size={18} /> : <XCircle size={18} />}{t.message}</div>))}</div>
    </ToastCtx.Provider>
  )
}

export function Confirm({ open, title, text, onYes, onNo, yesLabel = 'Delete' }) {
  if (!open) return null
  return (
    <div className="modal-bg" onClick={onNo}><div className="modal" onClick={(e) => e.stopPropagation()}>
      <h3>{title}</h3><p className="muted">{text}</p>
      <div className="row end"><button className="btn light" onClick={onNo}>Cancel</button><button className="btn danger" onClick={onYes}>{yesLabel}</button></div>
    </div></div>
  )
}

export const Loading = () => <div className="center-screen"><div className="spinner" /></div>
export const Empty = ({ children }) => <p className="empty">{children}</p>
export const ErrorBox = ({ children }) => children ? <div className="alert">{children}</div> : null

/** Label + input wrapper used by every form. */
export function Field({ label, error, children }) {
  return <label className="field"><span>{label}</span>{children}{error && <small className="err">{error}</small>}</label>
}

export function Badge({ children, tone }) { return <span className={`pill ${tone || ''}`}>{children}</span> }
