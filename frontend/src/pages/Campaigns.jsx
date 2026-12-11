import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Plus, Pencil, Trash2, Eye } from 'lucide-react'
import api, { errorInfo } from '../api'
import { PLATFORMS, STATUSES, platformLabel, money } from '../constants'
import { Confirm, Loading, Empty, ErrorBox, Badge, useToast } from '../ui'

const tone = { ACTIVE: 'green', PAUSED: 'amber', COMPLETED: 'gray', DRAFT: '' }

export default function Campaigns() {
  const [params, setParams] = useSearchParams()
  const [q, setQ] = useState(params.get('q') || '')
  const [platform, setPlatform] = useState('')
  const [status, setStatus] = useState('')
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  const [del, setDel] = useState(null)
  const notify = useToast()

  const load = () => api.get('/campaigns', { params: { q: q || undefined, platform: platform || undefined, status: status || undefined } })
    .then((r) => { setRows(r.data); setError('') }).catch((e) => setError(errorInfo(e).message))
  useEffect(() => { const t = setTimeout(load, 250); return () => clearTimeout(t) }, [q, platform, status]) // eslint-disable-line

  const remove = async () => {
    try { await api.delete(`/campaigns/${del.id}`); notify('Campaign deleted'); setDel(null); load() }
    catch (e) { notify(errorInfo(e).message, 'err'); setDel(null) }
  }

  return (
    <>
      <div className="page-head"><div><h1>Campaigns</h1><p className="muted">Create, search and manage your campaigns.</p></div>
        <Link className="btn" to="/campaigns/new"><Plus size={16} style={{ verticalAlign: -3 }} /> New campaign</Link></div>
      <div className="filters">
        <input placeholder="Search name or product" value={q} onChange={(e) => { setQ(e.target.value); setParams(e.target.value ? { q: e.target.value } : {}) }} style={{ padding: '10px 12px', border: '1px solid var(--line)', borderRadius: 10 }} />
        <select value={platform} onChange={(e) => setPlatform(e.target.value)}><option value="">All platforms</option>{PLATFORMS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select>
        <select value={status} onChange={(e) => setStatus(e.target.value)}><option value="">All statuses</option>{STATUSES.map((s) => <option key={s}>{s}</option>)}</select>
      </div>
      <ErrorBox>{error}</ErrorBox>
      <div className="card">
        {!rows ? <Loading /> : rows.length === 0 ? <Empty>{q || platform || status ? 'No campaigns match these filters.' : 'No campaigns yet. Create your first one to get started.'}</Empty> : (
          <div className="table-wrap"><table><thead><tr><th>Name</th><th>Product</th><th>Platform</th><th>Status</th><th className="num">Budget</th><th>Dates</th><th /></tr></thead><tbody>
            {rows.map((c) => (
              <tr key={c.id}><td><Link to={`/campaigns/${c.id}`}>{c.name}</Link></td><td>{c.product}</td><td>{platformLabel(c.platform)}</td>
                <td><Badge tone={tone[c.status]}>{c.status}</Badge></td><td className="num">{money(c.budget)}</td><td>{c.startDate || '-'} to {c.endDate || '-'}</td>
                <td className="row" style={{ flexWrap: 'nowrap' }}>
                  <Link className="btn sm light" to={`/campaigns/${c.id}`} title="View"><Eye size={14} /></Link>
                  <Link className="btn sm light" to={`/campaigns/${c.id}/edit`} title="Edit"><Pencil size={14} /></Link>
                  <button className="btn sm danger" onClick={() => setDel(c)} title="Delete"><Trash2 size={14} /></button></td></tr>))}
          </tbody></table></div>)}
      </div>
      <Confirm open={!!del} title="Delete this campaign?" text={del ? `"${del.name}" and all of its performance records will be removed. Linked ads are kept but unlinked.` : ''} onYes={remove} onNo={() => setDel(null)} />
    </>
  )
}
