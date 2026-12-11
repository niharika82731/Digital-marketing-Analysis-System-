import { Fragment, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api, { errorInfo } from '../api'
import { platformLabel, money, n } from '../constants'
import { Loading, ErrorBox, Badge, Empty } from '../ui'

export default function CampaignDetail() {
  const { id } = useParams(); const [d, setD] = useState(null); const [error, setError] = useState('')
  useEffect(() => { api.get(`/campaigns/${id}`).then((r) => setD(r.data)).catch((e) => setError(errorInfo(e).message)) }, [id])
  if (error) return <ErrorBox>{error}</ErrorBox>
  if (!d) return <Loading />
  const c = d.campaign, m = d.metrics
  const info = [['Product', c.product], ['Platform', platformLabel(c.platform)], ['Objective', c.objective], ['Target audience', c.targetAudience], ['Age group', c.ageGroup],
    ['Location', c.targetLocation], ['Budget', money(c.budget)], ['Dates', `${c.startDate || '-'} to ${c.endDate || '-'}`]]
  return (
    <>
      <div className="page-head"><div><h1>{c.name}</h1><Badge>{c.status}</Badge></div>
        <div className="row"><Link className="btn light" to={`/campaigns/${id}/edit`}>Edit</Link><Link className="btn" to="/reports">Open report</Link></div></div>
      <div className="grid2" style={{ marginTop: 16 }}>
        <div className="card"><h3>Details</h3><dl className="kv">{info.map(([k, v]) => <Fragment key={k}><dt>{k}</dt><dd>{v || '-'}</dd></Fragment>)}</dl></div>
        <div className="card"><h3>Performance (from your records)</h3>
          {m.impressions === 0 ? <Empty>No results yet. Add them on the Performance page.</Empty> :
            <dl className="kv"><dt>Impressions</dt><dd>{n(m.impressions)}</dd><dt>Clicks</dt><dd>{n(m.clicks)}</dd><dt>Conversions</dt><dd>{n(m.conversions)}</dd>
              <dt>Spent</dt><dd>{money(m.spent)}</dd><dt>CTR</dt><dd>{m.ctr}%</dd><dt>Conversion rate</dt><dd>{m.conversionRate}%</dd><dt>CPC / CPA</dt><dd>{m.cpc} / {m.cpa}</dd><dt>ROAS</dt><dd>{m.roas}</dd></dl>}</div>
      </div>
      <div className="card"><h3>Linked advertisements ({d.ads.length})</h3>
        {d.ads.length === 0 ? <Empty>No ads linked. Save an ad from the Ad creator or run a Creative analysis and choose this campaign.</Empty> :
          <table><thead><tr><th>Title</th><th>Type</th><th>Headline</th></tr></thead><tbody>{d.ads.map((a) => <tr key={a.id}><td>{a.title}</td><td><Badge>{a.adType}</Badge></td><td>{a.headline || '-'}</td></tr>)}</tbody></table>}</div>
    </>
  )
}
