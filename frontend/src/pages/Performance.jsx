import { useEffect, useState, useCallback } from 'react'
import { ResponsiveContainer, LineChart, Line, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid, Legend } from 'recharts'
import { Trash2, Upload } from 'lucide-react'
import api, { errorInfo } from '../api'
import { PLATFORMS, platformLabel, n, money, today } from '../constants'
import { Field, ErrorBox, Empty, Loading, Confirm, useToast } from '../ui'

const Chart = ({ title, children }) => <div className="card"><h3>{title}</h3><ResponsiveContainer width="100%" height={250}>{children}</ResponsiveContainer></div>
const grid = <CartesianGrid strokeDasharray="3 3" stroke="#e6e3f5" />

export default function Performance() {
  const notify = useToast()
  const [campaigns, setCampaigns] = useState([]); const [filter, setFilter] = useState({ campaignId: '', from: '', to: '' })
  const [data, setData] = useState(null); const [rows, setRows] = useState([]); const [error, setError] = useState(''); const [del, setDel] = useState(null)
  const [form, setForm] = useState({ campaignId: '', recordDate: today(), platform: 'INSTAGRAM', impressions: '', clicks: '', conversions: '', amountSpent: '', revenue: '' })
  const [fe, setFe] = useState({ message: '', fields: {} }); const [file, setFile] = useState(null); const [importCampaign, setImportCampaign] = useState(''); const [imp, setImp] = useState(null); const [busy, setBusy] = useState(false)

  const params = () => ({ campaignId: filter.campaignId || undefined, from: filter.from || undefined, to: filter.to || undefined })
  const load = useCallback(() => {
    Promise.all([api.get('/performance/analytics', { params: params() }), api.get('/performance', { params: params() })])
      .then(([a, r]) => { setData(a.data); setRows(r.data); setError('') }).catch((e) => setError(errorInfo(e).message))
  }, [filter]) // eslint-disable-line
  useEffect(() => { api.get('/campaigns').then((r) => setCampaigns(r.data)).catch(() => {}) }, [])
  useEffect(load, [load])

  const add = async (e) => {
    e.preventDefault(); const fields = {}
    if (!form.campaignId) fields.campaignId = 'Choose a campaign'
    ;['impressions', 'clicks', 'conversions', 'amountSpent', 'revenue'].forEach((k) => { if (form[k] === '' || Number(form[k]) < 0) fields[k] = 'Enter a number, 0 or more' })
    if (!fields.clicks && !fields.impressions && Number(form.clicks) > Number(form.impressions)) fields.clicks = 'Clicks cannot exceed impressions'
    if (!fields.conversions && !fields.clicks && Number(form.conversions) > Number(form.clicks)) fields.conversions = 'Conversions cannot exceed clicks'
    if (Object.keys(fields).length) return setFe({ message: '', fields })
    setFe({ message: '', fields: {} })
    try {
      await api.post('/performance', { ...form, campaignId: Number(form.campaignId), impressions: Number(form.impressions), clicks: Number(form.clicks), conversions: Number(form.conversions), amountSpent: Number(form.amountSpent), revenue: Number(form.revenue) })
      notify('Record added'); setForm({ ...form, impressions: '', clicks: '', conversions: '', amountSpent: '', revenue: '' }); load()
    } catch (ex) { setFe(errorInfo(ex)) }
  }
  const upload = async () => {
    if (!file) return notify('Choose a CSV file first', 'err')
    setBusy(true); setImp(null)
    const fd = new FormData(); fd.append('file', file); if (importCampaign) fd.append('campaignId', importCampaign)
    try { const r = await api.post('/performance/import', fd); setImp(r.data); notify(`${r.data.imported} records imported`); load() }
    catch (ex) { notify(errorInfo(ex).message, 'err'); setImp({ fatal: errorInfo(ex).message }) } finally { setBusy(false) }
  }
  const remove = async () => { try { await api.delete(`/performance/${del.id}`); notify('Record deleted'); setDel(null); load() } catch (ex) { notify(errorInfo(ex).message, 'err'); setDel(null) } }
  const sf = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const t = data?.totals

  return (
    <>
      <div className="page-head"><div><h1>Performance analytics</h1><p className="muted">Enter results manually or import a CSV. Metrics are calculated from your records.</p></div></div>
      <div className="filters">
        <select value={filter.campaignId} onChange={(e) => setFilter({ ...filter, campaignId: e.target.value })}><option value="">All campaigns</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select>
        <input type="date" value={filter.from} onChange={(e) => setFilter({ ...filter, from: e.target.value })} style={{ padding: 10, border: '1px solid var(--line)', borderRadius: 10 }} />
        <input type="date" value={filter.to} onChange={(e) => setFilter({ ...filter, to: e.target.value })} style={{ padding: 10, border: '1px solid var(--line)', borderRadius: 10 }} /></div>
      <ErrorBox>{error}</ErrorBox>
      {!data ? <Loading /> : <>
        <div className="kpis">{[['Impressions', n(t.impressions)], ['Clicks', n(t.clicks)], ['Conversions', n(t.conversions)], ['Spend', money(t.spent)], ['CTR', t.ctr + '%'], ['Conv. rate', t.conversionRate + '%'], ['CPC', t.cpc], ['CPA', t.cpa], ['ROAS', t.roas]].map(([k, v]) => <div className="card kpi" key={k}><span>{k}</span><strong>{v}</strong></div>)}</div>
        {data.byDate.length === 0 ? <div className="card"><Empty>No records in this range. Add results below or import a CSV to see charts.</Empty></div> : <>
          <div className="grid2">
            <Chart title="Performance over time"><LineChart data={data.byDate}>{grid}<XAxis dataKey="date" fontSize={11} /><YAxis fontSize={12} /><Tooltip /><Legend /><Line dataKey="impressions" stroke="#6366f1" dot={false} strokeWidth={2} /><Line dataKey="clicks" stroke="#10b981" dot={false} strokeWidth={2} /><Line dataKey="conversions" stroke="#f59e0b" dot={false} strokeWidth={2} /></LineChart></Chart>
            <Chart title="Advertising expenditure vs revenue"><BarChart data={data.byDate}>{grid}<XAxis dataKey="date" fontSize={11} /><YAxis fontSize={12} /><Tooltip /><Legend /><Bar dataKey="spent" fill="#ef4444" radius={[4, 4, 0, 0]} /><Bar dataKey="revenue" fill="#10b981" radius={[4, 4, 0, 0]} /></BarChart></Chart>
            <Chart title="Platform comparison: CTR (%)"><BarChart data={data.byPlatform.map((p) => ({ ...p, platform: platformLabel(p.platform) }))}>{grid}<XAxis dataKey="platform" fontSize={12} /><YAxis fontSize={12} /><Tooltip /><Bar dataKey="ctr" fill="#6366f1" radius={[6, 6, 0, 0]} /></BarChart></Chart>
            <Chart title="Clicks and conversions by platform"><BarChart data={data.byPlatform.map((p) => ({ ...p, platform: platformLabel(p.platform) }))}>{grid}<XAxis dataKey="platform" fontSize={12} /><YAxis fontSize={12} /><Tooltip /><Legend /><Bar dataKey="clicks" fill="#6366f1" radius={[6, 6, 0, 0]} /><Bar dataKey="conversions" fill="#8b5cf6" radius={[6, 6, 0, 0]} /></BarChart></Chart>
            <Chart title="CTR by campaign (%)"><BarChart data={data.byCampaign}>{grid}<XAxis dataKey="name" fontSize={11} /><YAxis fontSize={12} /><Tooltip /><Bar dataKey="ctr" fill="#8b5cf6" radius={[6, 6, 0, 0]} /></BarChart></Chart>
            <Chart title="ROAS by campaign"><BarChart data={data.byCampaign}>{grid}<XAxis dataKey="name" fontSize={11} /><YAxis fontSize={12} /><Tooltip /><Bar dataKey="roas" fill="#10b981" radius={[6, 6, 0, 0]} /></BarChart></Chart>
          </div></>}</>}
      <div className="grid2" style={{ marginTop: 16 }}>
        <form className="card" onSubmit={add} noValidate><h3>Add results manually</h3><ErrorBox>{fe.message}</ErrorBox>
          <div className="form-grid">
            <Field label="Campaign" error={fe.fields.campaignId}><select value={form.campaignId} onChange={sf('campaignId')}><option value="">Select...</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
            <Field label="Date"><input type="date" value={form.recordDate} onChange={sf('recordDate')} /></Field>
            <Field label="Platform"><select value={form.platform} onChange={sf('platform')}>{PLATFORMS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></Field>
            {[['impressions', 'Impressions'], ['clicks', 'Clicks'], ['conversions', 'Conversions'], ['amountSpent', 'Amount spent (₹)'], ['revenue', 'Revenue (₹)']].map(([k, l]) => <Field key={k} label={l} error={fe.fields[k]}><input type="number" min="0" step={k.includes('A') || k === 'revenue' ? '0.01' : '1'} value={form[k]} onChange={sf(k)} /></Field>)}</div>
          <button className="btn full">Add record</button></form>
        <div className="card"><h3>Import CSV</h3>
          <p className="muted">Required columns: <code>date, platform, impressions, clicks, conversions, amount_spent, revenue</code>. Optional: <code>campaign</code> (name). Without that column, rows go to the campaign selected below.</p>
          <Field label="Campaign for rows without a campaign column"><select value={importCampaign} onChange={(e) => setImportCampaign(e.target.value)}><option value="">None</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
          <div className="drop"><input type="file" accept=".csv" onChange={(e) => setFile(e.target.files[0] || null)} /></div>
          <button className="btn full" style={{ marginTop: 14 }} onClick={upload} disabled={busy}><Upload size={15} style={{ verticalAlign: -3 }} /> {busy ? 'Importing...' : 'Import'}</button>
          {imp && (imp.fatal ? <div className="alert">{imp.fatal}</div> : <div style={{ marginTop: 12 }}><p><b>{imp.imported}</b> imported, <b>{imp.skipped}</b> skipped of {imp.totalRows} rows.</p>{imp.errors.length > 0 && <ul className="list general">{imp.errors.map((x, i) => <li key={i}>{x}</li>)}</ul>}</div>)}</div>
      </div>
      <div className="card" style={{ marginTop: 16 }}><h3>Records</h3>{rows.length === 0 ? <Empty>No records.</Empty> : <div className="table-wrap"><table><thead><tr><th>Date</th><th>Campaign</th><th>Platform</th><th className="num">Impr.</th><th className="num">Clicks</th><th className="num">Conv.</th><th className="num">Spent</th><th className="num">CTR</th><th className="num">ROAS</th><th /></tr></thead><tbody>
        {rows.slice(0, 100).map((r) => <tr key={r.id}><td>{r.date}</td><td>{r.campaignName}</td><td>{platformLabel(r.platform)}</td><td className="num">{n(r.impressions)}</td><td className="num">{n(r.clicks)}</td><td className="num">{n(r.conversions)}</td><td className="num">{money(r.spent)}</td><td className="num">{r.ctr}%</td><td className="num">{r.roas}</td><td><button className="btn sm danger" onClick={() => setDel(r)}><Trash2 size={14} /></button></td></tr>)}</tbody></table></div>}
        {rows.length > 100 && <p className="muted">Showing the newest 100 of {rows.length} records.</p>}</div>
      <Confirm open={!!del} title="Delete this record?" text="The record will be removed from your analytics." onYes={remove} onNo={() => setDel(null)} />
    </>
  )
}
