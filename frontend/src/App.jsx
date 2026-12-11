import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuth } from './AuthContext'
import Layout from './components/Layout'
import Landing from './pages/Landing'
import Auth from './pages/Auth'
import Dashboard from './pages/Dashboard'
import Settings from './pages/Settings'
import Campaigns from './pages/Campaigns'
import CampaignForm from './pages/CampaignForm'
import CampaignDetail from './pages/CampaignDetail'
import AdCreator from './pages/AdCreator'
import CreativeAnalysis from './pages/CreativeAnalysis'
import Prediction from './pages/Prediction'
import Performance from './pages/Performance'
import Reports from './pages/Reports'

/** Only lets logged-in users through; others are sent to /login. */
function Protected({ children }) {
  const { user, loading } = useAuth()
  if (loading) return <div className="center-screen"><div className="spinner" /></div>
  return user ? children : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Auth mode="login" />} />
      <Route path="/register" element={<Auth mode="register" />} />
      <Route element={<Protected><Layout /></Protected>}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/campaigns" element={<Campaigns />} />
        <Route path="/campaigns/new" element={<CampaignForm />} />
        <Route path="/campaigns/:id/edit" element={<CampaignForm />} />
        <Route path="/campaigns/:id" element={<CampaignDetail />} />
        <Route path="/ad-creator" element={<AdCreator />} />
        <Route path="/creative-analysis" element={<CreativeAnalysis />} />
        <Route path="/prediction" element={<Prediction />} />
        <Route path="/analytics" element={<Performance />} />
        <Route path="/reports" element={<Reports />} />
        <Route path="/settings" element={<Settings />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
