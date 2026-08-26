import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import useAuth from '../hooks/useAuth'
import { dashboardService } from '../services/dashboardService'
import './Dashboard.css'

function Stat({ label, value }) { return <div className="dashboard-stat"><span>{label}</span><strong>{value}</strong></div> }

export default function Dashboard() {
  const { user } = useAuth()
  const role = user?.roles?.[0] || 'BUYER'
  const [data, setData] = useState({ bids: [], auctions: [], users: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const request = role === 'ADMIN' ? Promise.all([dashboardService.users(), dashboardService.auctions()]).then(([users, auctions]) => ({ users: users.data, auctions: auctions.data.content || [] })) : role === 'SELLER' ? dashboardService.myAuctions().then(({ data: auctions }) => ({ auctions: auctions.content || [] })) : dashboardService.myBids().then(({ data: bids }) => ({ bids }))
    request.then(setData).catch(() => setError('Dashboard data is unavailable right now.')).finally(() => setLoading(false))
  }, [role])

  const title = role === 'ADMIN' ? 'Control room' : role === 'SELLER' ? 'Your auction house' : 'Your activity'
  return <main className="dashboard-page"><div className="dashboard-heading"><div><p className="eyebrow">{role} VIEW</p><h1>{title}.</h1></div><Link className="button button-dark" to="/auctions">Browse the floor <span>↗</span></Link></div>{loading && <p className="state-message">Gathering your numbers...</p>}{error && <p className="state-message error-message">{error}</p>}{!loading && !error && <>{role === 'ADMIN' && <><div className="dashboard-stats"><Stat label="All users" value={data.users.length} /><Stat label="All auctions" value={data.auctions.length} /><Stat label="Active lots" value={data.auctions.filter((auction) => auction.status === 'ACTIVE').length} /></div><DashboardTable title="Recent auctions" items={data.auctions} /></>}{role === 'SELLER' && <><div className="dashboard-stats"><Stat label="Your lots" value={data.auctions.length} /><Stat label="Active" value={data.auctions.filter((auction) => auction.status === 'ACTIVE').length} /><Stat label="Completed" value={data.auctions.filter((auction) => auction.status === 'ENDED').length} /></div><DashboardTable title="Your auctions" items={data.auctions} /></>}{role === 'BUYER' && <><div className="dashboard-stats"><Stat label="Bids placed" value={data.bids.length} /><Stat label="Lots followed" value="0" /><Stat label="Wins" value="—" /></div><div className="dashboard-list"><p className="eyebrow">YOUR BIDS</p>{data.bids.length ? data.bids.slice(0, 8).map((bid) => <div className="dashboard-row" key={bid.id}><span>Lot #{bid.auctionId}</span><time>{new Date(bid.placedAt).toLocaleDateString()}</time><strong>₹{bid.amount}</strong></div>) : <p className="state-message">Your bidding history will appear here.</p>}</div></>}</>}</main>
}

function DashboardTable({ title, items }) { return <div className="dashboard-list"><div className="dashboard-list-heading"><p className="eyebrow">OVERVIEW</p><h2>{title}</h2></div>{items.slice(0, 8).map((item) => <Link className="dashboard-row" to={`/auctions/${item.id}`} key={item.id}><span>{item.title}</span><time>{item.status}</time><strong>{item.currentHighestBid ? `₹${item.currentHighestBid}` : `₹${item.startingPrice}`}</strong></Link>)}</div> }
