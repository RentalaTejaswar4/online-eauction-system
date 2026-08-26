import { Link } from 'react-router-dom'

const highlights = [
  ['01', 'Verified listings', 'Every auction is reviewed before it reaches the floor.'],
  ['02', 'Live bidding', 'Make your move with clear, real-time bid rules.'],
  ['03', 'Confident wins', 'Track every offer and celebrate the ones you take home.'],
]

export default function Home() {
  return (
    <main className="home-page">
      <section className="hero-panel">
        <div className="hero-copy">
          <p className="eyebrow">THE DIGITAL AUCTION HOUSE</p>
          <h1>Good things go to the highest bidder.</h1>
          <p className="hero-lede">
            Discover considered pieces, rare finds, and everyday icons in auctions designed for people who know what they want.
          </p>
          <div className="hero-actions">
            <Link className="button button-dark" to="/auctions">Explore auctions <span>↗</span></Link>
            <Link className="text-link" to="/register">Join the floor <span>→</span></Link>
          </div>
        </div>
        <div className="hero-art" aria-label="Abstract auction hammer illustration">
          <div className="art-sun" />
          <div className="art-hammer"><span /></div>
          <div className="art-caption">EST. 2026<br /><strong>EA / 01</strong></div>
        </div>
      </section>

      <section className="signal-row">
        {highlights.map(([number, title, copy]) => (
          <article key={number} className="signal">
            <span className="signal-number">{number}</span>
            <div><h2>{title}</h2><p>{copy}</p></div>
          </article>
        ))}
      </section>

      <section className="preview-section">
        <div><p className="eyebrow">ON THE BLOCK</p><h2>Something worth<br /><em>staying for.</em></h2></div>
        <Link className="text-link" to="/auctions">View all lots <span>→</span></Link>
      </section>
    </main>
  )
}
