import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { auctionService } from '../services/auctionService'
import { mediaUrl } from '../services/mediaUrl'
import useAuth from '../hooks/useAuth'
import { errorMessage } from '../utils/errorMessage'
import './AuctionDetails.css'

function formatRemaining(endTime) {
  const difference = new Date(endTime).getTime() - Date.now()
  if (difference <= 0) return 'Auction ended'
  const hours = Math.floor(difference / 3600000)
  const minutes = Math.floor((difference % 3600000) / 60000)
  const seconds = Math.floor((difference % 60000) / 1000)
  return `${hours}h ${minutes}m ${seconds}s left`
}

export default function AuctionDetails() {
  const { auctionId } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const [auction, setAuction] = useState(null)
  const [bids, setBids] = useState([])
  const [amount, setAmount] = useState('')
  const [remaining, setRemaining] = useState('')
  const [state, setState] = useState({ loading: true, error: '', message: '' })

  useEffect(() => {
    Promise.all([auctionService.getById(auctionId), auctionService.getBids(auctionId)]).then(([auctionResponse, bidsResponse]) => {
      setAuction(auctionResponse.data); setBids(bidsResponse.data); setRemaining(formatRemaining(auctionResponse.data.endTime))
    }).catch(() => setState({ loading: false, error: 'This lot could not be found.', message: '' })).finally(() => setState((current) => ({ ...current, loading: false })))
  }, [auctionId])

  useEffect(() => {
    if (!auction?.endTime) return undefined
    const timer = setInterval(() => setRemaining(formatRemaining(auction.endTime)), 1000)
    return () => clearInterval(timer)
  }, [auction?.endTime])

  async function placeBid(event) {
    event.preventDefault()
    if (!user) { navigate('/login'); return }
    setState((current) => ({ ...current, error: '', message: '' }))
    try {
      const { data } = await auctionService.placeBid(auctionId, amount)
      setBids((current) => [data, ...current]); setAuction((current) => ({ ...current, currentHighestBid: data.amount })); setAmount('')
      setState((current) => ({ ...current, message: 'Your bid is on the floor.' }))
    } catch (error) { setState((current) => ({ ...current, error: errorMessage(error, 'That bid could not be placed.') })) }
  }

  if (state.loading) return <main className="state-message details-state">Loading lot details...</main>
  if (!auction) return <main className="state-message details-state error-message">{state.error}</main>
  const minimumBid = (auction.currentHighestBid ? Number(auction.currentHighestBid) + Number(auction.minimumBidIncrement) : Number(auction.startingPrice)).toFixed(2)
  const isBuyer = user?.roles?.includes('BUYER')
  const isAuctionOwner = user?.username === auction.sellerUsername

  return (
    <main className="details-page">
      <Link className="back-link" to="/auctions">← Back to catalogue</Link>
      <div className="details-grid">
        <div className="details-image">
          {auction.imageUrl
            ? <img src={mediaUrl(auction.imageUrl)} alt={auction.title} />
            : <span>EA / {String(auction.id).padStart(2, '0')}</span>}
        </div>
        <section className="details-copy">
          <p className="eyebrow">{auction.categoryName || 'LOT'} / {auction.status}</p>
          <h1>{auction.title}</h1>
          <p className="details-description">{auction.description}</p>
          {auction.documentUrl && (
            <a className="auction-document-link" href={mediaUrl(auction.documentUrl)} target="_blank" rel="noreferrer">
              Download auction document
            </a>
          )}
          <dl className="details-facts">
            <div><dt>Current bid</dt><dd>{auction.currentHighestBid ? `₹${auction.currentHighestBid}` : `₹${auction.startingPrice}`}</dd></div>
            <div><dt>Seller</dt><dd>{auction.sellerUsername}</dd></div>
            <div><dt>Time</dt><dd className="timer">{remaining}</dd></div>
          </dl>
          {isBuyer && !isAuctionOwner
            ? <form className="bid-form" onSubmit={placeBid}>
              <label>Place your bid <span>Minimum ₹{minimumBid}</span>
                <input type="number" min={minimumBid} step="0.01" required value={amount} onChange={(event) => setAmount(event.target.value)} placeholder={minimumBid} />
              </label>
              <button className="button button-dark" type="submit">Place bid <span>→</span></button>
            </form>
            : !user
              ? <p className="form-foot"><Link to="/login">Sign in as a buyer</Link> to place a bid.</p>
              : <p className="form-foot">Only buyer accounts can place bids.</p>}
          {state.message && <p className="success-message">{state.message}</p>}
          {state.error && <p className="error-message">{state.error}</p>}
        </section>
      </div>
      <section className="bid-history">
        <div><p className="eyebrow">THE PAPER TRAIL</p><h2>Bid history</h2></div>
        {bids.length
          ? <div className="bid-list">{bids.map((bid) => (
            <div className="bid-row" key={bid.id}>
              <span>{bid.bidderUsername}</span>
              <time>{new Date(bid.placedAt).toLocaleString()}</time>
              <strong>₹{bid.amount}</strong>
            </div>
          ))}</div>
          : <p className="state-message">No bids yet. Be the first.</p>}
      </section>
    </main>
  )
}
