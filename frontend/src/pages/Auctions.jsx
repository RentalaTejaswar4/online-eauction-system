import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import AuctionDeleteButton from '../components/AuctionDeleteButton'
import { auctionService } from '../services/auctionService'
import { categoryService } from '../services/categoryService'
import { mediaUrl } from '../services/mediaUrl'
import { errorMessage } from '../utils/errorMessage'
import './Auctions.css'

export default function Auctions() {
  const [auctions, setAuctions] = useState([])
  const [categories, setCategories] = useState([])
  const [filters, setFilters] = useState({ search: '', categoryId: '', status: '', sort: 'createdAt,desc' })
  const [searchDraft, setSearchDraft] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => { categoryService.list().then(({ data }) => setCategories(data)).catch(() => {}) }, [])
  useEffect(() => {
    const params = { size: 12, sort: filters.sort, ...(filters.search && { search: filters.search }), ...(filters.categoryId && { categoryId: filters.categoryId }), ...(filters.status && { status: filters.status }) }
    auctionService.list(params).then(({ data }) => setAuctions(data.content || [])).catch((error) => setError(errorMessage(error, 'Auctions are unavailable right now.'))).finally(() => setLoading(false))
  }, [filters])

  useEffect(() => {
    setSearchDraft(filters.search)
  }, [filters.search])

  function updateFilter(field, value) { setFilters((current) => ({ ...current, [field]: value })) }

  function handleSearch() {
    updateFilter('search', searchDraft.trim())
  }

  return <main className="listing-page"><div className="page-heading"><div><p className="eyebrow">THE CURRENT CATALOGUE</p><h1>Find your next <em>favorite.</em></h1></div><span className="lot-count">{auctions.length} lots found</span></div><div className="catalogue-tools"><div className="catalogue-search-wrap"><input aria-label="Search auctions" placeholder="Search the catalogue" value={searchDraft} onChange={(event) => setSearchDraft(event.target.value)} onKeyDown={(event) => { if (event.key === 'Enter') handleSearch() }} /><button type="button" className="button button-dark catalogue-search-button" onClick={handleSearch}>Search</button></div><select aria-label="Filter by category" value={filters.categoryId} onChange={(event) => updateFilter('categoryId', event.target.value)}><option value="">All categories</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}</select><select aria-label="Filter by status" value={filters.status} onChange={(event) => updateFilter('status', event.target.value)}><option value="">All status</option><option value="ACTIVE">Active</option><option value="UPCOMING">Upcoming</option><option value="ENDED">Ended</option></select><select aria-label="Sort auctions" value={filters.sort} onChange={(event) => updateFilter('sort', event.target.value)}><option value="createdAt,desc">Newest</option><option value="endTime,asc">Ending soon</option></select></div>{loading && <p className="state-message">Loading the floor...</p>}{error && <p className="state-message error-message">{error}</p>}{!loading && !error && <div className="auction-grid">{auctions.map((auction) => <article className="auction-card" key={auction.id}><div className="auction-image">{auction.imageUrl ? <img src={mediaUrl(auction.imageUrl)} alt="" /> : <span>EA / {String(auction.id).padStart(2, '0')}</span>}</div><div className="auction-card-body"><p className="card-category">{auction.categoryName || 'Uncategorized'}</p><h2>{auction.title}</h2><p className="card-price">Current bid <strong>{auction.currentHighestBid ? `₹${auction.currentHighestBid}` : `₹${auction.startingPrice}`}</strong></p><div className="auction-card-actions"><Link className="card-link" to={`/auctions/${auction.id}`}>View lot <span>↗</span></Link><AuctionDeleteButton auction={auction} onDeleted={(id) => setAuctions((current) => current.filter((item) => item.id !== id))} /></div></div></article>)}</div>}{!loading && !error && auctions.length === 0 && <p className="state-message">No auctions match these filters.</p>}</main>
}
