import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { LayoutDashboard, Megaphone, PenTool, ScanSearch, BrainCircuit, BarChart3, FileText, Settings, LogOut, Search, Menu } from 'lucide-react'
import { useState } from 'react'
import { useAuth } from '../AuthContext'

// `ready: false` items are built in later phases; they are shown but disabled (no fake pages).
const NAV = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, ready: true },
  { to: '/campaigns', label: 'Campaigns', icon: Megaphone, ready: true },
  { to: '/ad-creator', label: 'Ad creator', icon: PenTool, ready: true },
  { to: '/creative-analysis', label: 'Creative analysis', icon: ScanSearch, ready: true },
  { to: '/prediction', label: 'Click prediction', icon: BrainCircuit, ready: true },
  { to: '/analytics', label: 'Performance', icon: BarChart3, ready: true },
  { to: '/reports', label: 'Reports', icon: FileText, ready: true },
  { to: '/settings', label: 'Settings', icon: Settings, ready: true },
]

export default function Layout() {
  const { user, logout } = useAuth()
  const nav = useNavigate()
  const [open, setOpen] = useState(false)
  const [q, setQ] = useState('')
  const initials = user.fullName.split(' ').map((s) => s[0]).slice(0, 2).join('').toUpperCase()

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'open' : ''}`}>
        <div className="brand"><span className="logo">D</span> Digital Marketing<br />Analysis</div>
        <nav>
          {NAV.map(({ to, label, icon: Icon, ready }) => ready ? (
            <NavLink key={to} to={to} end={to === '/dashboard'} onClick={() => setOpen(false)} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}><Icon size={18} />{label}</NavLink>
          ) : (
            <span key={to} className="nav-item disabled" title="Coming in a later phase"><Icon size={18} />{label}<em>Soon</em></span>
          ))}
        </nav>
        <button className="nav-item logout" onClick={() => { logout(); nav('/') }}><LogOut size={18} />Log out</button>
      </aside>
      <div className="main">
        <header className="topbar">
          <button className="icon-btn menu-btn" onClick={() => setOpen(!open)} aria-label="Menu"><Menu size={20} /></button>
          <form className="search" onSubmit={(e) => { e.preventDefault(); nav('/campaigns?q=' + encodeURIComponent(q)) }}><Search size={16} /><input placeholder="Search campaigns..." value={q} onChange={(e) => setQ(e.target.value)} /></form>
          <div className="profile"><div className="avatar">{initials}</div><div className="who"><b>{user.fullName}</b><span>{user.email}</span></div></div>
        </header>
        <main className="content"><Outlet /></main>
      </div>
    </div>
  )
}
