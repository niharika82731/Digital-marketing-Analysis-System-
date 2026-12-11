import { useEffect, useState } from 'react'
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts'
import api, { errorInfo } from '../api'
import { Field, ErrorBox, Empty, Loading, Badge, useToast } from '../ui'
import { platformLabel } from '../constants'

const pct = (v) => (v * 100).toFixed(1) + '%'
const toneOf = { Higher: 'green', Average: 'amber', Lower: 'red' }

export default function Prediction() {
  const notify = useToast()
  const [info, setInfo] = useState(null); const [infoErr, setInfoErr] = useState('')
  const [f, setF] = useState({}); const [campaigns, setCampaigns] = useState([]); const [campaignId, setCampaignId] = useState('')
  const [res, setRes] = useState(null); const [busy, setBusy] = useState(false); const [error, setError] = useState(''); const [hist, setHist] = useState([])

  const loadHist = () => api.get('/predictions').then((r) => setHist(r.data)).catch(() => {})
  useEffect(() => {
    api.get('/predictions/model-info').then((r) => {
      setInfo(r.data)
      setF(Object.fromEntries(r.data.features.map((x) => [x.name, x.type === 'categorical' ? x.options[0] : String(Math.round(x.default))])))
    }).catch((e) => setInfoErr(errorInfo(e).message))
    api.get('/campaigns').then((r) => setCampaigns(r.data)).catch(() => {}); loadHist()
  }, [])

  // Choosing a campaign pre-fills the fields that match it (platform, age group).
  const chooseCampaign = (id) => {
    setCampaignId(id); const c = campaigns.find((x) => String(x.id) === id); if (!c || !info) return
    const next = { ...f }
    info.features.forEach((x) => {
      if (x.name === 'platform' && x.options.includes(platformLabel(c.platform))) next.platform = platformLabel(c.platform)
      if (x.name === 'age_group' && x.options.includes(c.ageGroup)) next.age_group = c.ageGroup
    }); setF(next)
  }
  const run = async () => {
    setBusy(true); setError(''); setRes(null)
    try { const r = await api.post('/predictions', { campaignId: campaignId ? Number(campaignId) : null, features: f }); setRes(r.data); loadHist(); notify('Prediction saved') }
    catch (ex) { setError(errorInfo(ex).message) } finally { setBusy(false) }
  }

  if (infoErr) return <><div className="page-head"><h1>Click prediction</h1></div><ErrorBox>{infoErr}</ErrorBox><p className="muted">The prediction model runs in the ML service, which may be waking up or temporarily unavailable. Please wait a moment and refresh this page.</p></>
  if (!info) return <Loading />
  const best = info.metrics['Random Forest']
  const imp = info.feature_importance.map(([name, v]) => ({ name, importance: v }))

  return (
    <>
      <div className="page-head"><div><h1>Click prediction</h1><p className="muted">Random Forest estimate of the chance that an ad impression gets a click.</p></div></div>
      {info.is_synthetic && <div className="callout"><b>Demo mode.</b> The model was trained on a SYNTHETIC dataset ({info.data_source}), not real advertising data. Its results must not be presented as real-world findings.</div>}
      <div className="grid2">
        <div className="card"><h3>Ad setup</h3><ErrorBox>{error}</ErrorBox>
          <Field label="Pre-fill from campaign (optional)"><select value={campaignId} onChange={(e) => chooseCampaign(e.target.value)}><option value="">None</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
          <div className="form-grid">{info.features.map((x) => (
            <Field key={x.name} label={x.name.replace(/_/g, ' ')}>
              {x.type === 'categorical' ? <select value={f[x.name] || ''} onChange={(e) => setF({ ...f, [x.name]: e.target.value })}>{x.options.map((o) => <option key={o}>{o}</option>)}</select>
                : <input type="number" min={x.min} max={x.max} value={f[x.name] ?? ''} onChange={(e) => setF({ ...f, [x.name]: e.target.value })} />}</Field>))}</div>
          <button className="btn full" onClick={run} disabled={busy}>{busy ? 'Predicting...' : 'Predict click likelihood'}</button></div>
        <div className="card"><h3>Result</h3>{!res ? <Empty>Set up the ad and click Predict.</Empty> : (
          <div className="stack"><div><div className="big">{pct(res.click_probability)}</div><span className="muted">estimated click probability</span></div>
            <div className="row"><Badge tone={toneOf[res.category]}>{res.category} predicted likelihood</Badge><Badge>{res.predicted_click ? 'Predicted: click' : 'Predicted: no click'}</Badge></div>
            <p className="muted">Average click rate in the training data: {pct(res.base_rate)}. "Higher" means at least 1.3x that rate; "Lower" means at most 0.8x.</p>
            {res.warnings?.length > 0 && <ul className="list general">{res.warnings.map((w, i) => <li key={i}>{w}</li>)}</ul>}
            <div className="callout">{res.limitations}</div></div>)}</div>
      </div>
      <div className="grid2">
        <div className="card"><h3>Model comparison (test set)</h3><p className="muted">Trained on {info.train_rows.toLocaleString()} rows, tested on {info.test_rows.toLocaleString()}. Values come from the actual training run ({info.trained_at}).</p>
          <div className="table-wrap"><table><thead><tr><th>Model</th><th className="num">Accuracy</th><th className="num">Precision</th><th className="num">Recall</th><th className="num">F1</th><th className="num">ROC-AUC</th></tr></thead><tbody>
            {Object.entries(info.metrics).map(([k, m]) => <tr key={k}><td>{k}{k === 'Random Forest' && ' (used)'}</td><td className="num">{m.accuracy}</td><td className="num">{m.precision}</td><td className="num">{m.recall}</td><td className="num">{m.f1}</td><td className="num">{m.roc_auc}</td></tr>)}</tbody></table></div>
          <p className="muted" style={{ marginTop: 10 }}>Random Forest ROC-AUC is {best.roc_auc}; 0.5 means no better than chance, so treat predictions as rough estimates.</p></div>
        <div className="card"><h3>Feature importance (Random Forest)</h3>
          <ResponsiveContainer width="100%" height={260}><BarChart data={imp} layout="vertical" margin={{ left: 30 }}><CartesianGrid strokeDasharray="3 3" stroke="#e6e3f5" /><XAxis type="number" fontSize={12} /><YAxis type="category" dataKey="name" fontSize={12} width={100} /><Tooltip /><Bar dataKey="importance" fill="#6366f1" radius={[0, 6, 6, 0]} /></BarChart></ResponsiveContainer></div>
      </div>
      <div className="card"><h3>Recent predictions</h3>{hist.length === 0 ? <Empty>No predictions yet.</Empty> :
        <table><thead><tr><th>When</th><th className="num">Probability</th><th>Category</th></tr></thead><tbody>{hist.slice(0, 8).map((h) => <tr key={h.id}><td>{new Date(h.createdAt).toLocaleString('en-IN')}</td><td className="num">{pct(h.clickProbability)}</td><td><Badge tone={toneOf[h.category]}>{h.category}</Badge></td></tr>)}</tbody></table>}</div>
    </>
  )
}
