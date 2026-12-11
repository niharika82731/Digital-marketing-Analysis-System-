import { useEffect, useRef, useState } from 'react'
import { Copy, RefreshCw, Save, Trash2, Download } from 'lucide-react'
import api, { errorInfo } from '../api'
import { PLATFORMS, OBJECTIVES, TONES, platformLabel } from '../constants'
import { Field, ErrorBox, Empty, Confirm, useToast } from '../ui'

const THEMES = { Indigo: ['#1e1b4b', '#6366f1'], Sunset: ['#9a3412', '#f59e0b'], Emerald: ['#064e3b', '#10b981'] }

/** Splits text into lines of at most `max` characters (SVG text does not wrap by itself). */
const wrap = (text, max) => { const out = []; let line = ''; (text || '').split(/\s+/).forEach((w) => { if ((line + ' ' + w).trim().length > max) { out.push(line); line = w } else line = (line + ' ' + w).trim() }); if (line) out.push(line); return out.slice(0, 4) }

function Poster({ svgRef, headline, sub, cta, theme }) {
  const [a, b] = THEMES[theme]
  return (
    <svg ref={svgRef} xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 600" width="600" height="600">
      <defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor={a} /><stop offset="1" stopColor={b} /></linearGradient></defs>
      <rect width="600" height="600" fill="url(#g)" /><circle cx="520" cy="80" r="140" fill="#fff" opacity=".08" /><circle cx="60" cy="560" r="120" fill="#fff" opacity=".08" />
      <text fill="#fff" fontFamily="Arial, sans-serif" fontWeight="800" fontSize="46">{wrap(headline, 20).map((l, i) => <tspan key={i} x="50" y={140 + i * 56}>{l}</tspan>)}</text>
      <text fill="#fff" opacity=".9" fontFamily="Arial, sans-serif" fontSize="22">{wrap(sub, 38).map((l, i) => <tspan key={i} x="50" y={390 + i * 30}>{l}</tspan>)}</text>
      <rect x="50" y="500" rx="26" width={Math.max(150, (cta || '').length * 16 + 50)} height="52" fill="#fff" />
      <text x="75" y="534" fill={a} fontFamily="Arial, sans-serif" fontWeight="700" fontSize="22">{cta}</text>
    </svg>
  )
}

export default function AdCreator() {
  const notify = useToast()
  const [f, setF] = useState({ product: '', description: '', targetAudience: '', platform: 'INSTAGRAM', objective: 'Conversions', offer: '', tone: 'friendly' })
  const [out, setOut] = useState(null); const [variant, setVariant] = useState(0)
  const [err, setErr] = useState({ message: '', fields: {} }); const [busy, setBusy] = useState(false)
  const [campaigns, setCampaigns] = useState([]); const [campaignId, setCampaignId] = useState('')
  const [saved, setSaved] = useState([]); const [del, setDel] = useState(null)
  const [theme, setTheme] = useState('Indigo'); const svgRef = useRef()
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value })
  const setOutField = (k) => (e) => setOut({ ...out, [k]: e.target.value })

  const loadSaved = () => api.get('/ads/generated').then((r) => setSaved(r.data)).catch(() => {})
  useEffect(() => { api.get('/campaigns').then((r) => setCampaigns(r.data)).catch(() => {}); loadSaved() }, [])

  const generate = async (v) => {
    if (!f.product.trim()) return setErr({ message: '', fields: { product: 'Product or service name is required' } })
    setBusy(true); setErr({ message: '', fields: {} })
    try { const { data } = await api.post('/ads/generate', { ...f, platform: platformLabel(f.platform), variant: v }); setOut(data); setVariant(v) }
    catch (ex) { setErr(errorInfo(ex)) } finally { setBusy(false) }
  }
  const copy = (text) => navigator.clipboard.writeText(text).then(() => notify('Copied to clipboard'), () => notify('Copy failed', 'err'))
  const copyAll = () => copy(`${out.headline}\n\n${out.description}\n\n${out.caption}\n\nCTA: ${out.cta}\n${out.hashtags}`)
  const save = async () => {
    try { await api.post('/ads/generated', { ...out, product: f.product, platform: platformLabel(f.platform), tone: f.tone, campaignId: campaignId ? Number(campaignId) : null }); notify('Advertisement saved'); loadSaved() }
    catch (ex) { notify(errorInfo(ex).message, 'err') }
  }
  const remove = async () => { try { await api.delete(`/ads/generated/${del.id}`); notify('Deleted'); setDel(null); loadSaved() } catch (ex) { notify(errorInfo(ex).message, 'err'); setDel(null) } }

  // Draw the SVG poster onto a canvas and download it as PNG.
  const download = () => {
    const xml = new XMLSerializer().serializeToString(svgRef.current)
    const img = new Image()
    img.onload = () => { const c = document.createElement('canvas'); c.width = c.height = 1200; c.getContext('2d').drawImage(img, 0, 0, 1200, 1200)
      const a = document.createElement('a'); a.download = 'poster.png'; a.href = c.toDataURL('image/png'); a.click() }
    img.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(xml)
  }

  return (
    <>
      <div className="page-head"><div><h1>Advertisement creator</h1><p className="muted">Generates copy from templates, so no paid AI service is needed.</p></div></div>
      <div className="grid2">
        <div className="card"><h3>Product details</h3><ErrorBox>{err.message}</ErrorBox>
          <Field label="Product or service" error={err.fields.product}><input value={f.product} onChange={set('product')} placeholder="Eco water bottle" /></Field>
          <Field label="Description"><textarea value={f.description} onChange={set('description')} placeholder="Keeps drinks cold for 24 hours" /></Field>
          <Field label="Target audience"><input value={f.targetAudience} onChange={set('targetAudience')} placeholder="college students" /></Field>
          <div className="form-grid">
            <Field label="Platform"><select value={f.platform} onChange={set('platform')}>{PLATFORMS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></Field>
            <Field label="Objective"><select value={f.objective} onChange={set('objective')}>{OBJECTIVES.map((o) => <option key={o}>{o}</option>)}</select></Field>
            <Field label="Tone"><select value={f.tone} onChange={set('tone')}>{TONES.map((o) => <option key={o}>{o}</option>)}</select></Field>
            <Field label="Offer or discount"><input value={f.offer} onChange={set('offer')} placeholder="20% off this week" /></Field></div>
          <button className="btn full" onClick={() => generate(0)} disabled={busy}>{busy ? 'Generating...' : 'Generate advertisement'}</button></div>
        <div className="card"><h3>Preview and edit</h3>
          {!out ? <Empty>Fill in the product details and click Generate.</Empty> : (
            <div className="stack">
              <Field label="Headline"><input value={out.headline} onChange={setOutField('headline')} /></Field>
              <Field label="Promotional description"><textarea value={out.description} onChange={setOutField('description')} /></Field>
              <Field label="Social media caption"><textarea style={{ minHeight: 140 }} value={out.caption} onChange={setOutField('caption')} /></Field>
              <div className="form-grid"><Field label="Call to action"><input value={out.cta} onChange={setOutField('cta')} /></Field><Field label="Hashtags"><input value={out.hashtags} onChange={setOutField('hashtags')} /></Field></div>
              <Field label="Link to campaign (optional)"><select value={campaignId} onChange={(e) => setCampaignId(e.target.value)}><option value="">No campaign</option>{campaigns.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
              <div className="row"><button className="btn light" onClick={() => generate(variant + 1)}><RefreshCw size={15} style={{ verticalAlign: -3 }} /> Another version</button>
                <button className="btn light" onClick={copyAll}><Copy size={15} style={{ verticalAlign: -3 }} /> Copy all</button>
                <button className="btn" onClick={save}><Save size={15} style={{ verticalAlign: -3 }} /> Save ad</button></div>
            </div>)}</div>
      </div>
      {out && <div className="card"><h3>Poster</h3><div className="grid2"><div className="poster-wrap"><Poster svgRef={svgRef} headline={out.headline} sub={out.description} cta={out.cta} theme={theme} /></div>
        <div><Field label="Colour theme"><select value={theme} onChange={(e) => setTheme(e.target.value)}>{Object.keys(THEMES).map((t) => <option key={t}>{t}</option>)}</select></Field>
          <p className="muted">The poster uses the headline, description and CTA above. Edit them on the left and the poster updates.</p>
          <button className="btn" style={{ marginTop: 12 }} onClick={download}><Download size={15} style={{ verticalAlign: -3 }} /> Download PNG</button></div></div></div>}
      <div className="card" style={{ marginTop: 16 }}><h3>Saved advertisements</h3>
        {saved.length === 0 ? <Empty>No saved ads yet.</Empty> : <div className="table-wrap"><table><thead><tr><th>Product</th><th>Headline</th><th>Platform</th><th /></tr></thead><tbody>
          {saved.map((s) => <tr key={s.id}><td>{s.product}</td><td>{s.headline}</td><td>{s.platform}</td><td><button className="btn sm danger" onClick={() => setDel(s)}><Trash2 size={14} /></button></td></tr>)}</tbody></table></div>}</div>
      <Confirm open={!!del} title="Delete saved ad?" text="This removes the saved copy. The linked advertisement record stays on its campaign." onYes={remove} onNo={() => setDel(null)} />
    </>
  )
}
