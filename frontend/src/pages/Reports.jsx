import { useEffect, useState } from 'react'
import { Download, Printer } from 'lucide-react'
import api, { errorInfo } from '../api'
import { platformLabel, n, money } from '../constants'
import { Field, Loading, ErrorBox, Empty, Badge, useToast } from '../ui'

export default function Reports() {
  const notify = useToast()
  const [campaigns, setCampaigns] = useState(null); const [id, setId] = useState(''); const [r, setR] = useState(null); const [error, setError] = useState(''); const [busy, setBusy] = useState(false)
  useEffect(() => { api.get('/campaigns').then((x) => setCampaigns(x.data)).catch((e) => setError(errorInfo(e).message)) }, [])
  useEffect(() => { if (!id) return setR(null); setBusy(true); setError(''); api.get(`/reports/campaign/${id}`).then((x) => setR(x.data)).catch((e) => setError(errorInfo(e).message)).finally(() => setBusy(false)) }, [id])

  const csv = async () => {
    try { const x = await api.get(`/reports/campaign/${id}/csv`, { responseType: 'blob' }); const a = document.createElement('a'); a.href = URL.createObjectURL(x.data); a.download = `campaign-${id}-report.csv`; a.click(); notify('Report downloaded') }
    catch (ex) { notify(errorInfo(ex).message, 'err') }
  }
  if (!campaigns) return <Loading />
  const m = r?.metrics

  return (
    <>
      <div className="page-head"><div><h1>Reports</h1><p className="muted">One report per campaign: results, creative analysis, predictions and suggestions.</p></div>
        {r && <div className="row no-print"><button className="btn light" onClick={csv}><Download size={15} style={{ verticalAlign: -3 }} /> CSV</button><button className="btn" onClick={() => window.print()}><Printer size={15} style={{ verticalAlign: -3 }} /> Print / save as PDF</button></div>}</div>
      <div className="no-print" style={{ maxWidth: 360 }}><Field label="Campaign"><select value={id} onChange={(e) => setId(e.target.value)}><option value="">Select a campaign...</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field></div>
      <ErrorBox>{error}</ErrorBox>
      {campaigns.length === 0 && <div className="card"><Empty>Create a campaign first to generate a report.</Empty></div>}
      {busy && <Loading />}
      {r && !busy && <div className="stack">
        <div className="card"><h3>{r.campaign.name}</h3><dl className="kv"><dt>Product</dt><dd>{r.campaign.product}</dd><dt>Platform</dt><dd>{platformLabel(r.campaign.platform)}</dd><dt>Status</dt><dd>{r.campaign.status}</dd><dt>Budget</dt><dd>{money(r.campaign.budget)}</dd><dt>Linked ads</dt><dd>{r.ads}</dd></dl></div>
        <div className="card"><h3>Actual performance</h3>{m.impressions === 0 ? <Empty>No performance records yet.</Empty> : <div className="kpis">{[['Impressions', n(m.impressions)], ['Clicks', n(m.clicks)], ['Conversions', n(m.conversions)], ['Spend', money(m.spent)], ['Revenue', money(m.revenue)], ['CTR', m.ctr + '%'], ['Conv. rate', m.conversionRate + '%'], ['CPC', m.cpc], ['CPA', m.cpa], ['ROAS', m.roas]].map(([k, v]) => <div className="kpi" key={k}><span>{k}</span><strong>{v}</strong></div>)}</div>}</div>
        <div className="grid2">
          <div className="card"><h3>Measured findings</h3><p className="muted">Calculated from your data.</p><ul className="list measured">{r.measured.map((x, i) => <li key={i}>{x}</li>)}</ul></div>
          <div className="card"><h3>General recommendations</h3><p className="muted">Standard marketing guidance, not guaranteed outcomes.</p>{r.recommendations.length === 0 ? <Empty>Nothing to suggest right now.</Empty> : <ul className="list general">{r.recommendations.map((x, i) => <li key={i}>{x}</li>)}</ul>}</div></div>
        <div className="grid2">
          <div className="card"><h3>Creative analysis</h3>{r.creativeAnalyses.length === 0 ? <Empty>No analysed ads linked to this campaign.</Empty> : <table><tbody>{r.creativeAnalyses.map((c) => <tr key={c.advertisementId}><td>{c.title}</td><td><Badge>{c.type}</Badge></td><td>{c.suggestions.length} suggestions</td></tr>)}</tbody></table>}</div>
          <div className="card"><h3>ML predictions</h3>{r.predictions.length === 0 ? <Empty>No predictions linked to this campaign.</Empty> : <table><tbody>{r.predictions.map((p, i) => <tr key={i}><td>{(p.probability * 100).toFixed(1)}%</td><td><Badge>{p.category}</Badge></td><td>{new Date(p.createdAt).toLocaleDateString('en-IN')}</td></tr>)}</tbody></table>}</div></div>
        <p className="muted">{r.note}</p></div>}
    </>
  )
}
