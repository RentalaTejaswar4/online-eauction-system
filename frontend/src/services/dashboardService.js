import api from './api'

export const dashboardService = {
  myBids() { return api.get('/bids/my-bids') },
  myAuctions() { return api.get('/auctions/mine', { params: { size: 50 } }) },
  users() { return api.get('/admin/users') },
  updateUser(id, user) { return api.put(`/admin/users/${id}`, user) },
  setUserStatus(id, active) { return api.put(`/admin/users/${id}/status`, null, { params: { active } }) },
  sendPasswordReset(id) { return api.post(`/admin/users/${id}/password-reset`) },
  deleteUser(id) { return api.delete(`/admin/users/${id}`) },
  auctions() { return api.get('/admin/auctions', { params: { size: 50 } }) },
  setAuctionApproval(id, approved) {
    return api.put(`/admin/auctions/${id}/approve`, null, { params: { approved } })
  },
  approveAllAuctions() { return api.put('/admin/auctions/approve-all') },
  deleteAuction(id) { return api.delete(`/admin/auctions/${id}`) },
  terminateAllAuctions() { return api.delete('/admin/auctions/terminate-all') },
  deleteAllAuctions() { return api.delete('/admin/auctions') },
  bids() { return api.get('/admin/bids') },
  deleteBid(id) { return api.delete(`/admin/bids/${id}`) },
}
