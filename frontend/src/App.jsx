import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './layouts/AppLayout'
import ProtectedRoute from './routes/ProtectedRoute'
import Auctions from './pages/Auctions'
import AuctionDetails from './pages/AuctionDetails'
import Home from './pages/Home'
import Login from './pages/Login'
import OAuthCallback from './pages/OAuthCallback'
import ForgotPassword from './pages/ForgotPassword'
import ResetPassword from './pages/ResetPassword'
import VerifyEmail from './pages/VerifyEmail'
import AdminLogin from './pages/AdminLogin'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Profile from './pages/Profile'
import MyBids from './pages/MyBids'
import MyAuctions from './pages/MyAuctions'
import CreateAuction from './pages/CreateAuction'
import './App.css'

function App() {
  return <Routes><Route element={<AppLayout />}><Route path="/" element={<Home />} /><Route path="/auctions" element={<Auctions />} /><Route path="/auctions/:auctionId" element={<AuctionDetails />} /><Route path="/login" element={<Login />} /><Route path="/oauth/callback" element={<OAuthCallback />} /><Route path="/forgot-password" element={<ForgotPassword />} /><Route path="/reset-password" element={<ResetPassword />} /><Route path="/verify-email" element={<VerifyEmail />} /><Route path="/admin-login" element={<AdminLogin />} /><Route path="/register" element={<Register />} /><Route element={<ProtectedRoute />}><Route path="/dashboard" element={<Dashboard />} /><Route path="/profile" element={<Profile />} /><Route path="/my-bids" element={<MyBids />} /><Route path="/my-auctions" element={<MyAuctions />} /><Route path="/create-auction" element={<CreateAuction />} /></Route><Route path="*" element={<Navigate to="/" replace />} /></Route></Routes>
}

export default App
