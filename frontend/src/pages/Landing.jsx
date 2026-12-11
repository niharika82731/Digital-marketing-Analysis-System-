import { Link } from 'react-router-dom'
import { PenTool, ScanSearch, BrainCircuit, BarChart3 } from 'lucide-react'

const FEATURES = [
  [PenTool, 'Write ads faster', 'Generate headlines, captions, CTAs and hashtags from your product details.'],
  [ScanSearch, 'Check your creatives', 'Read text from images, spot weak CTAs and get measurable observations.'],
  [BrainCircuit, 'Estimate click likelihood', 'A Random Forest model trained on real ad data scores your ad setup.'],
  [BarChart3, 'See what actually worked', 'Import results and compare CTR, CPC, CPA and ROAS across platforms.'],
]

export default function Landing() {
  return (
    <div className="landing">
      <header className="l-nav"><div className="brand"><span className="logo">D</span> Digital Marketing Analysis</div>
        <div><Link className="btn ghost" to="/login">Log in</Link> <Link className="btn" to="/register">Create account</Link></div></header>
      <section className="hero">
        <h1>Know which ads will work before you spend on them.</h1>
        <p>Create ads, analyse creatives, predict click likelihood and track real campaign results in one workspace.</p>
        <Link className="btn big" to="/register">Start free</Link>
      </section>
      <section className="features">
        {FEATURES.map(([Icon, t, d]) => (<div className="card feature" key={t}><div className="f-icon"><Icon size={22} /></div><h3>{t}</h3><p>{d}</p></div>))}
      </section>
      <footer className="l-foot">B.Tech CSE major project. Predictions are estimates, not guarantees.</footer>
    </div>
  )
}
