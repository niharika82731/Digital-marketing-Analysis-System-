import { useEffect, useState } from 'react'
import { ResponsiveContainer, LineChart, Line, XAxis, YAxis, Tooltip, CartesianGrid, BarChart, Bar, Legend } from 'recharts'
import { Megaphone, Image, Eye, MousePointerClick, Target, Wallet, Percent, TrendingUp } from 'lucide-react'
import { Link } from 'react-router-dom'
import api, { errorInfo } from '../api'
import { useAuth } from '../AuthContext'

const n = (v) => Number(v || 0).toLocaleString('en-IN')
const money = (v) => '₹' + Number(v || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 })

export default function Dashboard() {
  const { user } = useAuth()
  const [d, setD] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => { api.get('/dashboard/summary').then((r) => setD(r.data)).catch((e) => setError(errorInfo(e).message)) }, [])

  if (error) return <div className="alert">{error}</div>
  if (!d) return <div className="center-screen"><div className="spinner" /></div>

  const kpis = [
    [Megaphone, 'Campaigns', n(d.totalCampaigns)], [Image, 'Advertisements', n(d.totalAds)],
    [Eye, 'Impressions', n(d.totalImpressions)], [MousePointerClick, 'Clicks', n(d.totalClicks)],
    [Target, 'Conversions', n(d.totalConversions)], [Wallet, 'Ad spend', money(d.totalSpend)],
    [Percent, 'Average CTR', d.avgCtr.toFixed(2) + '%'], [TrendingUp, 'Conversion rate', d.avgConversionRate.toFixed(2) + '%'],
  ]
  const empty = d.totalCampaigns === 0

  return (
    <>
      <div className="page-head"><div><h1>Hello, {user.fullName.split(' ')[0]}</h1><p className="muted">Figures below are calculated from your data in MySQL.</p></div>
        <div className="row"><Link className="btn" to="/campaigns/new">New campaign</Link><Link className="btn light" to="/ad-creator">Create ad</Link><Link className="btn light" to="/creative-analysis">Analyse creative</Link><Link className="btn light" to="/prediction">Predict clicks</Link><Link className="btn light" to="/analytics">Add results</Link></div></div>
      {empty && <div className="notice"><b>No data yet.</b> Create a campaign, then add results or import a CSV. Every figure stays at zero until you do.</div>}
      <div className="kpis">{kpis.map(([Icon, label, val]) => (
        <div className="card kpi" key={label}><div className="k-icon"><Icon size={18} /></div><span>{label}</span><strong>{val}</strong></div>))}</div>
      <div className="grid2">
        <div className="card"><h3>Performance over time</h3>
          {d.timeline.length === 0 ? <p className="empty">Performance records will plot here once you import results.</p> :
            <ResponsiveContainer width="100%" height={260}><LineChart data={d.timeline}><CartesianGrid strokeDasharray="3 3" stroke="#e6e3f5" /><XAxis dataKey="date" fontSize={12} /><YAxis fontSize={12} /><Tooltip /><Legend />
              <Line type="monotone" dataKey="impressions" stroke="#6366f1" strokeWidth={2} dot={false} /><Line type="monotone" dataKey="clicks" stroke="#10b981" strokeWidth={2} dot={false} /><Line type="monotone" dataKey="conversions" stroke="#f59e0b" strokeWidth={2} dot={false} /></LineChart></ResponsiveContainer>}</div>
        <div className="card"><h3>Platform comparison</h3>
          {d.platforms.length === 0 ? <p className="empty">No platform data yet.</p> :
            <ResponsiveContainer width="100%" height={260}><BarChart data={d.platforms}><CartesianGrid strokeDasharray="3 3" stroke="#e6e3f5" /><XAxis dataKey="platform" fontSize={12} /><YAxis fontSize={12} /><Tooltip /><Legend />
              <Bar dataKey="clicks" fill="#6366f1" radius={[6, 6, 0, 0]} /><Bar dataKey="conversions" fill="#8b5cf6" radius={[6, 6, 0, 0]} /></BarChart></ResponsiveContainer>}</div>
      </div>
      <div className="grid2">
        <div className="card"><h3>Recent campaigns</h3>
          {d.recentCampaigns.length === 0 ? <p className="empty">You have not created a campaign yet.</p> :
            <table><tbody>{d.recentCampaigns.map((c) => <tr key={c.id}><td>{c.name}</td><td>{c.platform}</td><td><span className="pill">{c.status}</span></td></tr>)}</tbody></table>}</div>
        <div className="card"><h3>Recent ad analyses</h3>
          {d.recentAnalyses.length === 0 ? <p className="empty">No creatives analysed yet.</p> :
            <table><tbody>{d.recentAnalyses.map((a) => <tr key={a.id}><td>{a.title}</td><td>{a.type}</td></tr>)}</tbody></table>}</div>
      </div>
    </>
  )
}
