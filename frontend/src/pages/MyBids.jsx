import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { auctionService } from '../services/auctionService'
import { dashboardService } from '../services/dashboardService'
import { errorMessage } from '../utils/errorMessage'
import { mediaUrl } from '../services/mediaUrl'
import './AccountPages.css'

export default function MyBids() {
  const [bids, setBids] = useState([])
  const [error, setError] = useState('')
  const [wonAuctions, setWonAuctions] = useState([])
  const [wonError, setWonError] = useState('')
  const [wonLoading, setWonLoading] = useState(true)
  const [payingAuctionId, setPayingAuctionId] = useState(null)
  const [paymentError, setPaymentError] = useState('')
  const [paymentNotice, setPaymentNotice] = useState('')

  useEffect(() => {
    let active = true
    dashboardService.myBids()
      .then(({ data }) => { if (active) setBids(data) })
      .catch(() => { if (active) setError('Your bids could not be loaded.') })
    auctionService.wonAuctions()
      .then(({ data }) => { if (active) setWonAuctions(data) })
      .catch(() => { if (active) setWonError('Your won auctions could not be loaded.') })
      .finally(() => { if (active) setWonLoading(false) })
    return () => { active = false }
  }, [])

  async function simulatePayment(auctionId) {
    setPayingAuctionId(auctionId)
    setPaymentError('')
    setPaymentNotice('')
    try {
      const { data } = await auctionService.demoPayment(auctionId)
      setWonAuctions((current) => current.map((auction) => auction.id === data.id ? data : auction))
      setPaymentNotice(`Demo payment complete for "${data.title}". No real money was charged.`)
    } catch (requestError) {
      setPaymentError(errorMessage(requestError, 'The demo payment could not be completed.'))
    } finally {
      setPayingAuctionId(null)
    }
  }

  return (
    <main className="account-page">
      <p className="eyebrow">BUYER / PAPER TRAIL</p>
      <h1>Your <em>bids.</em></h1>
      <section className="won-auctions" aria-labelledby="won-auctions-title">
        <div className="won-auctions-heading">
          <div><p className="eyebrow">SETTLEMENT</p><h2 id="won-auctions-title">Won auctions</h2></div>
          <p>Demo payments only — no real money is charged.</p>
        </div>
        {paymentError && <p className="error-message" role="alert">{paymentError}</p>}
        {paymentNotice && <p className="payment-notice" role="status">{paymentNotice}</p>}
        {wonError && <p className="error-message" role="alert">{wonError}</p>}
        {wonLoading
          ? <p className="state-message">Checking your won auctions…</p>
          : wonAuctions.length
            ? <div className="won-auction-list">
              {wonAuctions.map((auction) => (
                <article className="won-auction-card" key={auction.id}>
                  <Link className="won-auction-image" to={`/auctions/${auction.id}`} aria-label={`View ${auction.title}`}>
                    {auction.imageUrl
                      ? <img src={mediaUrl(auction.imageUrl)} alt="" />
                      : <span>EA / {String(auction.id).padStart(2, '0')}</span>}
                  </Link>
                  <div className="won-auction-details">
                    <p className="eyebrow">LOT #{auction.id}</p>
                    <h3><Link to={`/auctions/${auction.id}`}>{auction.title}</Link></h3>
                    <p className="winning-amount">Winning bid <strong>₹{auction.winningAmount}</strong></p>
                    <span className={`payment-status ${auction.paymentStatus.toLowerCase()}`}>
                      {auction.paymentStatus === 'PAID' ? 'Paid' : 'Payment due'}
                    </span>
                    {auction.paidAt && <p className="payment-date">Paid {new Date(auction.paidAt).toLocaleString()}</p>}
                  </div>
                  {auction.paymentStatus === 'PAID'
                    ? <span className="payment-complete">Payment complete</span>
                    : <button
                      className="button button-dark"
                      type="button"
                      disabled={payingAuctionId === auction.id}
                      onClick={() => simulatePayment(auction.id)}
                    >
                      {payingAuctionId === auction.id ? 'Processing…' : <>Simulate payment <span>→</span></>}
                    </button>}
                </article>
              ))}
            </div>
            : !wonError && <p className="state-message">Auctions you win will appear here.</p>}
      </section>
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
