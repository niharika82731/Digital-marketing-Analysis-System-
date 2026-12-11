import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import api, { errorInfo } from '../api'
import { PLATFORMS, STATUSES, OBJECTIVES, AGE_GROUPS } from '../constants'
import { Field, Loading, ErrorBox, useToast } from '../ui'

const EMPTY = { name: '', product: '', platform: 'INSTAGRAM', objective: 'Awareness', targetAudience: '', ageGroup: '25-34', targetLocation: '', budget: '', startDate: '', endDate: '', status: 'DRAFT' }

/** Used for both "create" (/campaigns/new) and "edit" (/campaigns/:id/edit). */
export default function CampaignForm() {
  const { id } = useParams(); const nav = useNavigate(); const notify = useToast()
  const [f, setF] = useState(EMPTY); const [loading, setLoading] = useState(!!id)
  const [err, setErr] = useState({ message: '', fields: {} }); const [busy, setBusy] = useState(false)

  useEffect(() => { if (id) api.get(`/campaigns/${id}`).then((r) => { const c = r.data.campaign; setF({ ...EMPTY, ...Object.fromEntries(Object.entries(c).map(([k, v]) => [k, v ?? ''])) }) }).catch((e) => setErr(errorInfo(e))).finally(() => setLoading(false)) }, [id])
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    const fields = {}
    if (!f.name.trim()) fields.name = 'Campaign name is required'
    if (!f.product.trim()) fields.product = 'Product or service is required'
    if (f.budget !== '' && Number(f.budget) < 0) fields.budget = 'Budget cannot be negative'
    if (f.startDate && f.endDate && f.endDate < f.startDate) fields.endDate = 'End date cannot be before start date'
    if (Object.keys(fields).length) return setErr({ message: '', fields })
    setBusy(true); setErr({ message: '', fields: {} })
    const body = { ...f, budget: f.budget === '' ? 0 : Number(f.budget), startDate: f.startDate || null, endDate: f.endDate || null }
    try { const r = id ? await api.put(`/campaigns/${id}`, body) : await api.post('/campaigns', body); notify(id ? 'Campaign updated' : 'Campaign created'); nav(`/campaigns/${r.data.id}`) }
    catch (ex) { setErr(errorInfo(ex)) } finally { setBusy(false) }
  }
  if (loading) return <Loading />
  const sel = (k, opts) => <select value={f[k]} onChange={set(k)}>{opts.map((o) => Array.isArray(o) ? <option key={o[0]} value={o[0]}>{o[1]}</option> : <option key={o}>{o}</option>)}</select>

  return (
    <>
      <div className="page-head"><div><h1>{id ? 'Edit campaign' : 'Create campaign'}</h1></div></div>
      <form className="card" onSubmit={submit} noValidate>
        <ErrorBox>{err.message}</ErrorBox>
        <div className="form-grid">
          <Field label="Campaign name" error={err.fields.name}><input value={f.name} onChange={set('name')} placeholder="Diwali sale 2026" /></Field>
          <Field label="Product / service" error={err.fields.product}><input value={f.product} onChange={set('product')} placeholder="Eco water bottle" /></Field>
          <Field label="Platform">{sel('platform', PLATFORMS)}</Field>
          <Field label="Objective">{sel('objective', OBJECTIVES)}</Field>
          <Field label="Target audience"><input value={f.targetAudience} onChange={set('targetAudience')} placeholder="College students, fitness lovers" /></Field>
          <Field label="Age group">{sel('ageGroup', AGE_GROUPS)}</Field>
          <Field label="Target location"><input value={f.targetLocation} onChange={set('targetLocation')} placeholder="Hyderabad" /></Field>
          <Field label="Budget (₹)" error={err.fields.budget}><input type="number" min="0" step="0.01" value={f.budget} onChange={set('budget')} /></Field>
          <Field label="Start date"><input type="date" value={f.startDate} onChange={set('startDate')} /></Field>
          <Field label="End date" error={err.fields.endDate}><input type="date" value={f.endDate} onChange={set('endDate')} /></Field>
          <Field label="Status">{sel('status', STATUSES)}</Field>
        </div>
        <div className="row end"><button type="button" className="btn light" onClick={() => nav(-1)}>Cancel</button><button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Save campaign'}</button></div>
      </form>
    </>
  )
}
