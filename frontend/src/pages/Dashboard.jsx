import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import AuctionDeleteButton from '../components/AuctionDeleteButton'
import AdminUserManagement from '../components/AdminUserManagement'
import useAuth from '../hooks/useAuth'
import { dashboardService } from '../services/dashboardService'
import { errorMessage } from '../utils/errorMessage'
import { mediaUrl } from '../services/mediaUrl'
import './Dashboard.css'

function Stat({ label, value }) { return <div className="dashboard-stat"><span>{label}</span><strong>{value}</strong></div> }

export default function Dashboard() {
  const { user } = useAuth()
  const role = user?.roles?.includes('ADMIN') ? 'ADMIN' : user?.roles?.[0] || 'BUYER'
  const [data, setData] = useState({ bids: [], auctions: [], users: [], bidsError: '' })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionBusy, setActionBusy] = useState(false)
  const [actionMessage, setActionMessage] = useState('')
  const [reviewingAuctionId, setReviewingAuctionId] = useState(null)
  const [approvalFeedback, setApprovalFeedback] = useState(null)
  const [approvingAllAuctions, setApprovingAllAuctions] = useState(false)

  const loadDashboard = useCallback(() => {
    const request = role === 'ADMIN'
      ? Promise.all([
        dashboardService.users(),
        dashboardService.auctions(),
        dashboardService.bids().then(({ data: bids }) => ({ bids, bidsError: '' }))
          .catch(() => ({ bids: [], bidsError: 'Bid moderation data is unavailable. Check that the backend is up to date and your admin access is valid.' })),
      ]).then(([users, auctions, bids]) => ({
        users: users.data,
        auctions: auctions.data.content || [],
        ...bids,
      }))
      : role === 'SELLER'
        ? dashboardService.myAuctions().then(({ data: auctions }) => ({ auctions: auctions.content || [] }))
        : dashboardService.myBids().then(({ data: bids }) => ({ bids }))
    return request
  }, [role])

  useEffect(() => {
    const request = loadDashboard()
    request
      .then((dashboardData) => setData((current) => ({ ...current, ...dashboardData })))
      .catch(() => setError('Dashboard data is unavailable right now.'))
      .finally(() => setLoading(false))
  }, [loadDashboard])

  const runAdminAction = async (kind) => {
    const isTerminate = kind === 'terminate'
    const confirmed = window.confirm(isTerminate
      ? 'Terminate all auctions? They will be cancelled and remain in the catalogue.'
      : 'Delete all auctions permanently? This will also remove all bids and watchlist entries.')
    if (!confirmed) return

    setActionBusy(true)
    setActionMessage('')
    try {
      if (isTerminate) await dashboardService.terminateAllAuctions()
      else await dashboardService.deleteAllAuctions()
      const refreshed = await loadDashboard()
      setData(refreshed)
      setActionMessage(isTerminate ? 'All auctions have been terminated.' : 'All auctions have been deleted.')
    } catch {
      setActionMessage('The auction action could not be completed.')
    } finally {
      setActionBusy(false)
    }
  }

  const deleteBid = async (bid) => {
    if (!window.confirm(`Delete the ₹${bid.amount} bid by ${bid.bidderUsername}?`)) return
    setActionBusy(true)
    setActionMessage('')
    try {
      await dashboardService.deleteBid(bid.id)
      setData((current) => ({ ...current, bids: current.bids.filter((item) => item.id !== bid.id) }))
      setActionMessage('The bid was deleted.')
    } catch {
      setActionMessage('The bid could not be deleted.')
    } finally {
      setActionBusy(false)
    }
  }

  const reviewAuction = async (auction, approved) => {
    if (!approved && !window.confirm(`Reject "${auction.title}"? This will cancel the auction.`)) return

    setReviewingAuctionId(auction.id)
    setApprovalFeedback(null)
    try {
      const { data: updatedAuction } = await dashboardService.setAuctionApproval(auction.id, approved)
      setData((current) => ({
        ...current,
        auctions: current.auctions.map((item) => item.id === updatedAuction.id ? updatedAuction : item),
      }))
      setApprovalFeedback({
        type: 'success',
        text: approved
          ? `"${updatedAuction.title}" is approved and visible to buyers.`
          : `"${updatedAuction.title}" was rejected and cancelled.`,
      })
    } catch (requestError) {
      setApprovalFeedback({
        type: 'error',
        text: errorMessage(requestError, 'The auction approval could not be updated.'),
      })
    } finally {
      setReviewingAuctionId(null)
    }
  }

  const approveAllAuctions = async () => {
    if (!window.confirm('Approve all pending auctions? They will become visible to buyers.')) return

    setApprovingAllAuctions(true)
    setApprovalFeedback(null)
    try {
      const { data: result } = await dashboardService.approveAllAuctions()
      setData((current) => ({
        ...current,
        auctions: current.auctions.map((auction) =>
          !auction.approved && auction.status !== 'CANCELLED' && auction.status !== 'ENDED'
            ? { ...auction, approved: true }
            : auction),
      }))
      setApprovalFeedback({ type: 'success', text: result.message })
    } catch (requestError) {
      setApprovalFeedback({
        type: 'error',
        text: errorMessage(requestError, 'Pending auctions could not be approved.'),
      })
    } finally {
      setApprovingAllAuctions(false)
    }
  }

  const removeDeletedAuction = (auctionId) => {
    setData((current) => ({
      ...current,
      auctions: current.auctions.filter((auction) => auction.id !== auctionId),
    }))
  }

  const title = role === 'ADMIN' ? 'Control room' : role === 'SELLER' ? 'Your auction house' : 'Your activity'
  const pendingAuctions = role === 'ADMIN'
    ? data.auctions.filter((auction) =>
      !auction.approved && auction.status !== 'CANCELLED' && auction.status !== 'ENDED')
    : []
  return (
    <main className="dashboard-page">
      <div className="dashboard-heading">
        <div><p className="eyebrow">{role} VIEW</p><h1>{title}.</h1></div>
        <div className="dashboard-heading-actions">
          {role === 'ADMIN' && (
            <>
              <button className="button button-danger-outline" type="button" disabled={actionBusy} onClick={() => runAdminAction('terminate')}>
                Terminate all
              </button>
              <button className="button button-danger" type="button" disabled={actionBusy} onClick={() => runAdminAction('delete')}>
                Delete all
              </button>
            </>
          )}
          <Link className="button button-dark" to="/auctions">Browse the floor <span>↗</span></Link>
        </div>
      </div>
      {actionMessage && <p className="dashboard-action-message">{actionMessage}</p>}
      {loading && <p className="state-message">Gathering your numbers...</p>}
      {error && <p className="state-message error-message">{error}</p>}
      {!loading && !error && (
        <>
          {role === 'ADMIN' && (
            <>
              <div className="dashboard-stats">
                <Stat label="All users" value={data.users.length} />
                <Stat label="All auctions" value={data.auctions.length} />
                <Stat label="Active lots" value={data.auctions.filter((auction) => auction.status === 'ACTIVE').length} />
              </div>
              <section className="dashboard-list auction-approvals" aria-labelledby="auction-approvals-title">
                <div className="dashboard-list-heading">
                  <div><p className="eyebrow">MODERATION</p><h2 id="auction-approvals-title">Pending auction approvals</h2></div>
                  <div className="auction-approval-heading-actions">
                    <span className="admin-user-count">{pendingAuctions.length} pending</span>
                    <button
                      className="button button-dark"
                      type="button"
                      disabled={approvingAllAuctions || reviewingAuctionId !== null}
                      onClick={approveAllAuctions}
                    >
                      {approvingAllAuctions ? 'Approving…' : 'Approve all pending'}
                    </button>
                  </div>
                </div>
                {approvalFeedback && (
                  <p className={`approval-feedback ${approvalFeedback.type}`} role={approvalFeedback.type === 'error' ? 'alert' : 'status'}>
                    {approvalFeedback.text}
                  </p>
                )}
                {pendingAuctions.length
                  ? pendingAuctions.map((auction) => (
                    <div className="auction-approval-row" key={auction.id}>
                      <div className="auction-approval-info">
                        <p className="eyebrow">LOT #{auction.id} / {auction.status}</p>
                        <Link to={`/auctions/${auction.id}`}>{auction.title}</Link>
                        <span>Seller: {auction.sellerUsername}</span>
                      </div>
                      <strong>₹{auction.currentHighestBid || auction.startingPrice}</strong>
                      <div className="auction-approval-actions">
                        <button
                          className="button button-dark"
                          type="button"
                          disabled={approvingAllAuctions || reviewingAuctionId !== null}
                          onClick={() => reviewAuction(auction, true)}
                        >
                          {reviewingAuctionId === auction.id ? 'Saving…' : 'Approve'}
                        </button>
                        <button
                          className="button button-danger-outline"
                          type="button"
                          disabled={approvingAllAuctions || reviewingAuctionId !== null}
                          onClick={() => reviewAuction(auction, false)}
                        >
                          Reject
                        </button>
                      </div>
                    </div>
                  ))
                  : <p className="state-message">There are no lots awaiting review.</p>}
              </section>
              <AdminUserManagement
                users={data.users}
                currentAdminId={user?.id}
                onUserUpdated={(updatedUser) => setData((current) => ({
                  ...current,
                  users: current.users.map((item) => item.id === updatedUser.id ? updatedUser : item),
                }))}
                onUserDeleted={(userId) => setData((current) => ({
                  ...current,
                  users: current.users.filter((item) => item.id !== userId),
                }))}
              />
              <DashboardTable title="Recent auctions" items={data.auctions} onAuctionDeleted={removeDeletedAuction} />
              <div className="dashboard-list">
                <div className="dashboard-list-heading"><p className="eyebrow">MODERATION</p><h2>All bids</h2></div>
                {data.bidsError
                  ? <p className="state-message error-message">{data.bidsError}</p>
                  : data.bids.length ? data.bids.map((bid) => (
                  <div className="dashboard-row admin-bid-row" key={bid.id}>
                    <span>Lot #{bid.auctionId}</span>
                    <time>{bid.bidderUsername} / {new Date(bid.placedAt).toLocaleString()}</time>
                    <strong>₹{bid.amount}</strong>
                    <button className="button button-danger-outline" type="button" disabled={actionBusy} onClick={() => deleteBid(bid)}>Delete bid</button>
                  </div>
                )) : <p className="state-message">No bids have been placed.</p>}
              </div>
            </>
          )}
          {role === 'SELLER' && (
            <>
              <div className="dashboard-stats">
                <Stat label="Your lots" value={data.auctions.length} />
                <Stat label="Active" value={data.auctions.filter((auction) => auction.status === 'ACTIVE').length} />
                <Stat label="Completed" value={data.auctions.filter((auction) => auction.status === 'ENDED').length} />
              </div>
              <DashboardTable title="Your auctions" items={data.auctions} onAuctionDeleted={removeDeletedAuction} />
            </>
          )}
          {role === 'BUYER' && (
            <>
              <div className="dashboard-stats">
                <Stat label="Bids placed" value={data.bids.length} />
                <Stat label="Lots followed" value="0" />
                <Stat label="Wins" value="—" />
              </div>
              <div className="dashboard-list">
                <p className="eyebrow">YOUR BIDS</p>
                {data.bids.length ? data.bids.slice(0, 8).map((bid) => (
                  <div className="dashboard-row dashboard-buyer-row" key={bid.id}>
                    <span>Lot #{bid.auctionId}</span>
                    <time>{new Date(bid.placedAt).toLocaleDateString()} / {bid.auctionStatus || 'ACTIVE'}</time>
                    <strong>₹{bid.amount}</strong>
                  </div>
                )) : <p className="state-message">Your bidding history will appear here.</p>}
              </div>
            </>
          )}
        </>
      )}
    </main>
  )
}

function DashboardTable({ title, items, onAuctionDeleted }) { return <div className="dashboard-list"><div className="dashboard-list-heading"><p className="eyebrow">OVERVIEW</p><h2>{title}</h2></div>{items.slice(0, 8).map((item) => <div className="seller-dashboard-item" key={item.id}><Link className="dashboard-row seller-dashboard-row" to={`/auctions/${item.id}`}><span className="seller-dashboard-image">{item.imageUrl ? <img src={mediaUrl(item.imageUrl)} alt="" /> : `EA / ${String(item.id).padStart(2, '0')}`}</span><span>{item.title}</span><time>{item.status} / {item.bidCount || 0} bids</time><strong>{item.currentHighestBid ? `₹${item.currentHighestBid}` : `₹${item.startingPrice}`}</strong></Link><AuctionDeleteButton auction={item} onDeleted={onAuctionDeleted} /></div>)}</div> }
