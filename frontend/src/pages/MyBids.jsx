import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { dashboardService } from '../services/dashboardService'
import './AccountPages.css'

export default function MyBids() {
  const [bids, setBids] = useState([])
  const [error, setError] = useState('')
  useEffect(() => { dashboardService.myBids().then(({ data }) => setBids(data)).catch(() => setError('Your bids could not be loaded.')) }, [])
  return (
    <main className="account-page">
      <p className="eyebrow">BUYER / PAPER TRAIL</p>
      <h1>Your <em>bids.</em></h1>
      {error && <p className="error-message">{error}</p>}
      {!error && (
        <div className="account-list">
          {bids.length ? bids.map((bid) => (
            <Link className="account-row" to={`/auctions/${bid.auctionId}`} key={bid.id}><span>Lot #{bid.auctionId}</span><time>{new Date(bid.placedAt).toLocaleString()} / {bid.auctionStatus || 'ACTIVE'}</time><strong>₹{bid.amount}</strong></Link>
          )) : <p className="state-message">You have not placed a bid yet.</p>}
        </div>
      )}
    </main>
  )
}
