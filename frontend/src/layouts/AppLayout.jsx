import { NavLink, Outlet } from 'react-router-dom'
import useAuth from '../hooks/useAuth'

export default function AppLayout() {
  const { user, logout } = useAuth()

  return (
    <div className="app-frame">
      <header className="site-header">
        <NavLink className="brand" to="/"><span className="brand-mark">E</span><span>eauction</span></NavLink>
        <nav className="main-nav" aria-label="Main navigation">
          <NavLink to="/auctions">Auctions</NavLink>
          {user && <NavLink to="/dashboard">Dashboard</NavLink>}
          {user?.roles?.includes('BUYER') && <NavLink to="/my-bids">My bids</NavLink>}
          {user?.roles?.includes('SELLER') && <NavLink to="/my-auctions">My auctions</NavLink>}
          {user?.roles?.includes('SELLER') && <NavLink to="/create-auction">Sell a lot</NavLink>}
          {user && <NavLink to="/profile">Profile</NavLink>}
        </nav>
        <div className="header-actions">
          {user ? <button className="button button-small" onClick={logout}>Log out</button> : <NavLink className="button button-small" to="/login">Sign in</NavLink>}
          <span className="header-dot" aria-hidden="true" />
        </div>
      </header>
      <Outlet />
      <footer className="site-footer"><span>EAUCTION / ONLINE SINCE 2026</span><span>MAKE YOUR MOVE</span></footer>
    </div>
  )
}
