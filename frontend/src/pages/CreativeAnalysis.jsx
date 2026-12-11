import { Fragment, useEffect, useState } from 'react'
import api, { errorInfo } from '../api'
import { Field, ErrorBox, Empty, Badge, useToast } from '../ui'

function Result({ a }) {
  return (
    <div className="stack">
      <div className="callout">{a.disclaimer}</div>
      <div><h3>Measured observations</h3>
        {a.observations?.length ? <dl className="kv">{a.observations.map((o, i) => <Fragment key={i}><dt>{o.label}</dt><dd>{String(o.value)}</dd></Fragment>)}</dl> : <Empty>No measurements available.</Empty>}</div>
      {a.type !== 'text' && <div><h3>Extracted text (OCR)</h3>{!a.ocr_available ? <p className="muted">OCR is not available: install Tesseract on the machine running the ML service.</p> : a.extracted_text ? <p style={{ whiteSpace: 'pre-wrap' }}>{a.extracted_text}</p> : <p className="muted">No readable text found.</p>}</div>}
      {a.keywords?.length > 0 && <div><h3>Keywords</h3><div className="row">{a.keywords.map((k) => <Badge key={k}>{k}</Badge>)}</div></div>}
      {a.missing?.length > 0 && <div><h3>Missing elements</h3><div className="row">{a.missing.map((k) => <Badge key={k} tone="red">{k}</Badge>)}</div></div>}
      {a.frames?.length > 0 && <div><h3>Extracted frames</h3><div className="frames">{a.frames.map((f) => <div key={f.index}>{f.image_base64 && <img alt={`frame ${f.index}`} src={`data:image/jpeg;base64,${f.image_base64}`} />}<small>{f.timestamp}s · brightness {f.brightness}{f.text ? ` · "${f.text.slice(0, 30)}"` : ''}</small></div>)}</div></div>}
      <div><h3>General suggestions</h3>{a.suggestions?.length ? <ul className="list general">{a.suggestions.map((s, i) => <li key={i}>{s}</li>)}</ul> : <p className="muted">Nothing to flag.</p>}</div>
    </div>
  )
}

export default function CreativeAnalysis() {
  const notify = useToast()
  const [tab, setTab] = useState('image'); const [campaigns, setCampaigns] = useState([]); const [campaignId, setCampaignId] = useState('')
  const [file, setFile] = useState(null); const [preview, setPreview] = useState(null); const [title, setTitle] = useState('')
  const [t, setT] = useState({ headline: '', description: '', promoText: '', cta: '' })
  const [busy, setBusy] = useState(false); const [error, setError] = useState(''); const [result, setResult] = useState(null); const [history, setHistory] = useState([])

  const loadHistory = () => api.get('/creative').then((r) => setHistory(r.data)).catch(() => {})
  useEffect(() => { api.get('/campaigns').then((r) => setCampaigns(r.data)).catch(() => {}); loadHistory() }, [])

  const pick = (e) => { const f = e.target.files[0]; setFile(f || null); setResult(null); setPreview(f && tab === 'image' ? URL.createObjectURL(f) : null) }
  const switchTab = (k) => { setTab(k); setFile(null); setPreview(null); setResult(null); setError('') }

  const run = async () => {
    setError(''); setResult(null)
    if (tab !== 'text' && !file) return setError('Please choose a file first')
    setBusy(true)
    try {
      let r
      if (tab === 'text') r = await api.post('/creative/text', { ...t, title, campaignId: campaignId ? Number(campaignId) : null })
      else { const fd = new FormData(); fd.append('file', file); if (campaignId) fd.append('campaignId', campaignId); if (title) fd.append('title', title); r = await api.post(`/creative/${tab}`, fd) }
      setResult(r.data.analysis); notify('Analysis complete'); loadHistory()
    } catch (ex) { setError(errorInfo(ex).message) } finally { setBusy(false) }
  }
  const open = (id) => api.get(`/creative/${id}`).then((r) => { setResult(r.data.analysis); setTab(r.data.analysis.type || 'image'); window.scrollTo({ top: 0, behavior: 'smooth' }) }).catch((e) => notify(errorInfo(e).message, 'err'))
  const st = (k) => (e) => setT({ ...t, [k]: e.target.value })

  return (
    <>
      <div className="page-head"><div><h1>Creative analysis</h1><p className="muted">Measures your ad creative and flags missing elements. It does not predict customer engagement.</p></div></div>
      <div className="tabs">{['image', 'text', 'video'].map((k) => <button key={k} className={`tab ${tab === k ? 'on' : ''}`} onClick={() => switchTab(k)}>{k[0].toUpperCase() + k.slice(1)} ad</button>)}</div>
      <div className="grid2">
        <div className="card"><h3>{tab === 'text' ? 'Ad text' : tab === 'image' ? 'Upload image' : 'Upload video'}</h3><ErrorBox>{error}</ErrorBox>
          <Field label="Title (optional)"><input value={title} onChange={(e) => setTitle(e.target.value)} /></Field>
          {tab === 'text' ? <>
            <Field label="Headline"><input value={t.headline} onChange={st('headline')} /></Field>
            <Field label="Description"><textarea value={t.description} onChange={st('description')} /></Field>
            <Field label="Promotional text"><input value={t.promoText} onChange={st('promoText')} placeholder="20% off this week" /></Field>
            <Field label="Call to action"><input value={t.cta} onChange={st('cta')} placeholder="Shop now" /></Field></> :
            <div className="drop"><input type="file" key={tab} accept={tab === 'image' ? '.jpg,.jpeg,.png,.webp' : '.mp4'} onChange={pick} />
              <p className="muted" style={{ marginTop: 8 }}>{tab === 'image' ? 'JPG, JPEG, PNG or WebP' : 'MP4 only. Five frames are sampled.'}</p>
              {preview && <img className="preview" src={preview} alt="preview" />}</div>}
          <Field label="Link to campaign (optional)"><select value={campaignId} onChange={(e) => setCampaignId(e.target.value)}><option value="">No campaign</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
          <button className="btn full" onClick={run} disabled={busy}>{busy ? 'Analysing...' : 'Analyse'}</button></div>
        <div className="card"><h3>Results</h3>{busy ? <div className="center-screen"><div className="spinner" /></div> : result ? <Result a={result} /> : <Empty>Results will appear here.</Empty>}</div>
      </div>
      <div className="card"><h3>Recent analyses</h3>{history.length === 0 ? <Empty>No analyses yet.</Empty> :
        <table><thead><tr><th>Title</th><th>Type</th><th>Keywords</th><th /></tr></thead><tbody>{history.map((h) => <tr key={h.advertisementId}><td>{h.title}</td><td><Badge>{h.type}</Badge></td><td>{h.keywords || '-'}</td><td><button className="btn sm light" onClick={() => open(h.advertisementId)}>View</button></td></tr>)}</tbody></table>}</div>
    </>
  )
}
