import { useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import useAuth from '../hooks/useAuth'

export default function AppLayout() {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const closeMenu = () => setMenuOpen(false)

  return (
    <div className="app-frame">
      <header className="site-header">
        <NavLink className="brand" to="/" onClick={closeMenu}><span className="brand-mark">E</span><span>eauction</span></NavLink>
        <nav id="main-navigation" className={`main-nav${menuOpen ? ' is-open' : ''}`} aria-label="Main navigation">
          <NavLink to="/auctions" onClick={closeMenu}>Auctions</NavLink>
          {user && <NavLink to="/dashboard" onClick={closeMenu}>Dashboard</NavLink>}
          {user?.roles?.includes('BUYER') && <NavLink to="/my-bids" onClick={closeMenu}>My bids</NavLink>}
          {user?.roles?.includes('SELLER') && <NavLink to="/my-auctions" onClick={closeMenu}>My auctions</NavLink>}
          {user?.roles?.includes('SELLER') && <NavLink to="/create-auction" onClick={closeMenu}>Sell a lot</NavLink>}
          {user && <NavLink to="/profile" onClick={closeMenu}>Profile</NavLink>}
        </nav>
        <div className="header-actions">
          {user ? <button className="button button-small" onClick={logout}>Log out</button> : <NavLink className="button button-small" to="/login">Sign in</NavLink>}
          <span className="header-dot" aria-hidden="true" />
        </div>
        <button
          className={`menu-toggle${menuOpen ? ' is-open' : ''}`}
          type="button"
          aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
          aria-expanded={menuOpen}
          aria-controls="main-navigation"
          onClick={() => setMenuOpen((open) => !open)}
        >
          <span />
          <span />
          <span />
        </button>
      </header>
      <Outlet />
      <footer className="site-footer"><span>EAUCTION / ONLINE SINCE 2026</span><span>MAKE YOUR MOVE</span></footer>
    </div>
  )
}
