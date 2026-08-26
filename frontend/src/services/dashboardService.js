import api from './api'

export const dashboardService = {
  myBids() { return api.get('/bids/my-bids') },
  myAuctions() { return api.get('/auctions/mine', { params: { size: 50 } }) },
  users() { return api.get('/admin/users') },
  auctions() { return api.get('/admin/auctions', { params: { size: 50 } }) },
}
