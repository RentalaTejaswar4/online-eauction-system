import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import AuctionDeleteButton from '../components/AuctionDeleteButton'
import { dashboardService } from '../services/dashboardService'
import { mediaUrl } from '../services/mediaUrl'
import './AccountPages.css'

export default function MyAuctions() {
  const [auctions, setAuctions] = useState([])
  const [error, setError] = useState('')
  useEffect(() => { dashboardService.myAuctions().then(({ data }) => setAuctions(data.content || [])).catch(() => setError('Your auctions could not be loaded.')) }, [])
  return <main className="account-page"><p className="eyebrow">SELLER / CATALOGUE</p><h1>Your <em>lots.</em></h1>{error && <p className="error-message">{error}</p>}{!error && <div className="account-list">{auctions.length ? auctions.map((auction) => <div className="seller-auction-item" key={auction.id}><Link className="account-row seller-auction-row" to={`/auctions/${auction.id}`}><span className="seller-auction-image">{auction.imageUrl ? <img src={mediaUrl(auction.imageUrl)} alt="" /> : `EA / ${String(auction.id).padStart(2, '0')}`}</span><span>{auction.title}</span><time>{auction.status} / {auction.bidCount || 0} bids</time><strong>{auction.currentHighestBid ? `₹${auction.currentHighestBid}` : `₹${auction.startingPrice}`}</strong></Link><AuctionDeleteButton auction={auction} onDeleted={(id) => setAuctions((current) => current.filter((item) => item.id !== id))} /></div>) : <p className="state-message">You have not created an auction yet.</p>}</div>}</main>
}
