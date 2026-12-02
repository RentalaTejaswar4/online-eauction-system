import api from './api'

export const dashboardService = {
  myBids() { return api.get('/bids/my-bids') },
  myAuctions() { return api.get('/auctions/mine', { params: { size: 50 } }) },
  users() { return api.get('/admin/users') },
  auctions() { return api.get('/admin/auctions', { params: { size: 50 } }) },
  deleteAuction(id) { return api.delete(`/admin/auctions/${id}`) },
  terminateAllAuctions() { return api.delete('/admin/auctions/terminate-all') },
  deleteAllAuctions() { return api.delete('/admin/auctions') },
  bids() { return api.get('/admin/bids') },
  deleteBid(id) { return api.delete(`/admin/bids/${id}`) },
}
