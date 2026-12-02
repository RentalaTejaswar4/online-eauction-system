import { useState } from 'react'
import useAuth from '../hooks/useAuth'
import { auctionService } from '../services/auctionService'
import { dashboardService } from '../services/dashboardService'
import { errorMessage } from '../utils/errorMessage'
import './AuctionDeleteButton.css'

export default function AuctionDeleteButton({ auction, onDeleted }) {
  const { user } = useAuth()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const isAdmin = user?.roles?.includes('ADMIN')
  const isOwnerSeller = user?.roles?.includes('SELLER')
    && String(user.id) === String(auction.sellerId)

  if (!isAdmin && !isOwnerSeller) return null

  async function handleDelete() {
    if (!window.confirm(`Permanently delete "${auction.title}" and its bids?`)) return

    setBusy(true)
    setError('')
    try {
      if (isAdmin) await dashboardService.deleteAuction(auction.id)
      else await auctionService.delete(auction.id)
      onDeleted(auction.id)
    } catch (requestError) {
      setError(errorMessage(requestError, 'The auction could not be deleted.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auction-delete-control">
      <button className="auction-delete-button" type="button" disabled={busy} onClick={handleDelete}>
        {busy ? 'Deleting…' : 'Delete'}
      </button>
      {error && <span className="auction-delete-error" role="alert">{error}</span>}
    </div>
  )
}
