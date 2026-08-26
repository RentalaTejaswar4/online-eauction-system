import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { dashboardService } from '../services/dashboardService'
import './AccountPages.css'

export default function MyAuctions() {
  const [auctions, setAuctions] = useState([])
  const [error, setError] = useState('')
  useEffect(() => { dashboardService.myAuctions().then(({ data }) => setAuctions(data.content || [])).catch(() => setError('Your auctions could not be loaded.')) }, [])
  return <main className="account-page"><p className="eyebrow">SELLER / CATALOGUE</p><h1>Your <em>lots.</em></h1>{error && <p className="error-message">{error}</p>}{!error && <div className="account-list">{auctions.length ? auctions.map((auction) => <Link className="account-row" to={`/auctions/${auction.id}`} key={auction.id}><span>{auction.title}</span><time>{auction.status}</time><strong>{auction.currentHighestBid ? `₹${auction.currentHighestBid}` : `₹${auction.startingPrice}`}</strong></Link>) : <p className="state-message">You have not created an auction yet.</p>}</div>}</main>
}
