import api from './api'

export const auctionService = {
  list(params = {}) { return api.get('/auctions', { params }) },
  getById(id) { return api.get(`/auctions/${id}`) },
  getBids(id) { return api.get(`/auctions/${id}/bids`) },
  wonAuctions() { return api.get('/auctions/won') },
  demoPayment(id) { return api.post(`/auctions/${id}/demo-payment`) },
  placeBid(id, amount) { return api.post(`/auctions/${id}/bids`, { amount: Number(amount) }) },
  create(details) {
    return api.post('/auctions', details, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  delete(id) { return api.delete(`/auctions/${id}`) },
}
